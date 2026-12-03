package com.smartpark.parking;

import static com.smartpark.common.InputNormalizer.normalize;

import com.smartpark.common.ConflictException;
import com.smartpark.common.NotFoundException;
import com.smartpark.lot.ParkingLot;
import com.smartpark.lot.ParkingLotRepository;
import com.smartpark.lot.ParkingLotService;
import com.smartpark.parking.dto.CheckInRequest;
import com.smartpark.parking.dto.CheckOutResponse;
import com.smartpark.parking.dto.ParkedVehicleResponse;
import com.smartpark.parking.dto.SessionResponse;
import com.smartpark.vehicle.Vehicle;
import com.smartpark.vehicle.VehicleRepository;
import com.smartpark.vehicle.VehicleService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParkingService {

    private final ParkingSessionRepository sessions;
    private final VehicleRepository vehicles;
    private final ParkingLotRepository lots;
    private final Clock clock;
    private final EntityManager em;

    public ParkingService(ParkingSessionRepository sessions, VehicleRepository vehicles,
                          ParkingLotRepository lots, Clock clock, EntityManager em) {
        this.sessions = sessions;
        this.vehicles = vehicles;
        this.lots = lots;
        this.clock = clock;
        this.em = em;
    }

    /** Lock order is always vehicle, then lot, so parallel check-ins cannot deadlock. */
    @Transactional
    public SessionResponse checkIn(CheckInRequest r) {
        String plate = normalize(r.licensePlate());
        Vehicle vehicle = vehicles.findByIdForUpdate(plate).orElseThrow(() -> vehicleNotFound(plate));
        sessions.findByVehicleLicensePlateAndStatus(plate, SessionStatus.ACTIVE).ifPresent(s -> {
            throw new ConflictException("Vehicle " + plate + " is already parked in lot " + s.getLot().getLotId());
        });
        String lotId = normalize(r.lotId());
        ParkingLot lot = lots.findByIdForUpdate(lotId).orElseThrow(() -> lotNotFound(lotId));
        lot.occupy();
        return SessionResponse.from(sessions.save(new ParkingSession(vehicle, lot, clock.instant())));
    }

    @Transactional
    public CheckOutResponse checkOut(String licensePlate) {
        String plate = normalize(licensePlate);
        // lock order vehicle -> session -> lot; serializes check-out with check-in of the same car
        vehicles.findByIdForUpdate(plate).orElseThrow(() -> vehicleNotFound(plate));
        ParkingSession s = sessions.findByVehicleLicensePlateAndStatus(plate, SessionStatus.ACTIVE)
                .orElseThrow(() -> new ConflictException("Vehicle " + plate + " is not parked"));
        // self-invocation joins this transaction, which is what we want
        CheckOutResponse r = closeSession(s.getId(), SessionStatus.CHECKED_OUT);
        if (r.status() != SessionStatus.CHECKED_OUT) {
            // auto-checkout closed it between our read and the lock
            throw new ConflictException("Vehicle " + plate + " is not parked");
        }
        return r;
    }

    /** Locks the session row so a manual and an automatic close can never release the spot twice. */
    @Transactional
    public CheckOutResponse closeSession(Long sessionId, SessionStatus finalStatus) {
        ParkingSession s = sessions.findById(sessionId)
                .orElseThrow(() -> new NotFoundException("Parking session " + sessionId + " not found"));
        // the instance may already be managed (stale); refresh re-reads its state under a row lock
        em.refresh(s, LockModeType.PESSIMISTIC_WRITE);
        if (s.getStatus() != SessionStatus.ACTIVE) {
            return CheckOutResponse.from(s);
        }
        ParkingLot lot = lots.findByIdForUpdate(s.getLot().getLotId())
                .orElseThrow(() -> lotNotFound(s.getLot().getLotId()));
        Instant out = clock.instant();
        long minutes = CostCalculator.minutesParked(s.getCheckInTime(), out);
        s.close(out, minutes, CostCalculator.cost(minutes, lot.getCostPerMinute()), finalStatus);
        lot.release();
        return CheckOutResponse.from(s);
    }

    @Transactional(readOnly = true)
    public List<ParkedVehicleResponse> parkedVehicles(String rawLotId) {
        String lotId = normalize(rawLotId);
        if (!lots.existsById(lotId)) {
            throw lotNotFound(lotId);
        }
        return sessions.findByLotLotIdAndStatusOrderByCheckInTimeAsc(lotId, SessionStatus.ACTIVE).stream()
                .map(ParkedVehicleResponse::from).toList();
    }

    private static NotFoundException vehicleNotFound(String plate) {
        return new NotFoundException("Vehicle " + plate + " not found");
    }

    private static NotFoundException lotNotFound(String lotId) {
        return new NotFoundException("Parking lot " + lotId + " not found");
    }
}
