package com.smartpark.parking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpark.common.ConflictException;
import com.smartpark.lot.ParkingLot;
import com.smartpark.lot.ParkingLotRepository;
import com.smartpark.parking.dto.CheckInRequest;
import com.smartpark.parking.dto.CheckOutResponse;
import com.smartpark.vehicle.Vehicle;
import com.smartpark.vehicle.VehicleRepository;
import com.smartpark.vehicle.VehicleType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ParkingServiceTest {

    private static final Instant T = Instant.parse("2026-01-01T10:00:00Z");

    private final ParkingSessionRepository sessions = mock(ParkingSessionRepository.class);
    private final VehicleRepository vehicles = mock(VehicleRepository.class);
    private final ParkingLotRepository lots = mock(ParkingLotRepository.class);
    private final EntityManager em = mock(EntityManager.class);
    private final Vehicle car = new Vehicle("CAR-1", VehicleType.CAR, "Ann Lee");
    private ParkingLot lot;

    @BeforeEach
    void setUp() {
        lot = new ParkingLot("L1", "Main St", 2, new BigDecimal("0.50"));
        when(vehicles.findByIdForUpdate("CAR-1")).thenReturn(Optional.of(car));
        when(lots.findByIdForUpdate("L1")).thenReturn(Optional.of(lot));
        when(sessions.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private ParkingService service(Instant now) {
        return new ParkingService(sessions, vehicles, lots, Clock.fixed(now, ZoneOffset.UTC), em);
    }

    @Test
    void checkIn_fullLot_throwsConflict() {
        lot.occupy();
        lot.occupy();
        assertThatThrownBy(() -> service(T).checkIn(new CheckInRequest("CAR-1", "L1")))
                .isInstanceOf(ConflictException.class).hasMessage("Parking lot L1 is full");
        assertThat(lot.getOccupiedSpaces()).isEqualTo(2);
        verify(sessions, never()).save(any());
    }

    @Test
    void checkIn_alreadyParked_throwsConflict() {
        ParkingLot other = new ParkingLot("L0", "x", 5, new BigDecimal("1.00"));
        when(sessions.findByVehicleLicensePlateAndStatus("CAR-1", SessionStatus.ACTIVE))
                .thenReturn(Optional.of(new ParkingSession(car, other, T)));
        assertThatThrownBy(() -> service(T).checkIn(new CheckInRequest("car-1", "L1")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Vehicle CAR-1 is already parked in lot L0");
        assertThat(lot.getOccupiedSpaces()).isZero();
        verify(sessions, never()).save(any());
    }

    @Test
    void checkIn_incrementsOccupied() {
        var r = service(T).checkIn(new CheckInRequest(" car-1 ", "L1"));
        assertThat(lot.getOccupiedSpaces()).isEqualTo(1);
        assertThat(r.licensePlate()).isEqualTo("CAR-1");
        assertThat(r.lotId()).isEqualTo("L1");
        assertThat(r.checkInTime()).isEqualTo(T);
        assertThat(r.status()).isEqualTo(SessionStatus.ACTIVE);
    }

    @Test
    void checkOut_notParked_throwsConflict() {
        assertThatThrownBy(() -> service(T).checkOut("CAR-1"))
                .isInstanceOf(ConflictException.class).hasMessage("Vehicle CAR-1 is not parked");
    }

    @Test
    void checkOut_decrementsOccupiedAndComputesCost() {
        lot.occupy();
        ParkingSession s = new ParkingSession(car, lot, T);
        when(sessions.findByVehicleLicensePlateAndStatus("CAR-1", SessionStatus.ACTIVE)).thenReturn(Optional.of(s));
        when(sessions.findById(any())).thenReturn(Optional.of(s));

        CheckOutResponse r = service(T.plusSeconds(90)).checkOut("car-1");

        assertThat(lot.getOccupiedSpaces()).isZero();
        assertThat(r.minutesParked()).isEqualTo(2);
        assertThat(r.costPerMinute()).isEqualByComparingTo("0.50");
        assertThat(r.cost()).isEqualTo(new BigDecimal("1.00"));
        assertThat(r.checkOutTime()).isEqualTo(T.plusSeconds(90));
        assertThat(r.status()).isEqualTo(SessionStatus.CHECKED_OUT);
    }

    @Test
    void checkOut_autoClosedBeforeLock_throwsConflictWithoutRelease() {
        lot.occupy();
        ParkingSession s = new ParkingSession(car, lot, T);
        when(sessions.findByVehicleLicensePlateAndStatus("CAR-1", SessionStatus.ACTIVE)).thenReturn(Optional.of(s));
        when(sessions.findById(any())).thenReturn(Optional.of(s));
        // the locked refresh sees the scheduler's committed close
        doAnswer(inv -> {
            s.close(T.plusSeconds(900), 15, new BigDecimal("7.50"), SessionStatus.AUTO_CHECKED_OUT);
            return null;
        }).when(em).refresh(s, LockModeType.PESSIMISTIC_WRITE);

        assertThatThrownBy(() -> service(T.plusSeconds(960)).checkOut("CAR-1"))
                .isInstanceOf(ConflictException.class).hasMessage("Vehicle CAR-1 is not parked");
        assertThat(lot.getOccupiedSpaces()).isEqualTo(1);
        assertThat(s.getStatus()).isEqualTo(SessionStatus.AUTO_CHECKED_OUT);
    }

    @Test
    void closeSession_alreadyClosed_changesNothing() {
        lot.occupy();
        ParkingSession s = new ParkingSession(car, lot, T);
        s.close(T.plusSeconds(60), 1, new BigDecimal("0.50"), SessionStatus.CHECKED_OUT);
        when(sessions.findById(7L)).thenReturn(Optional.of(s));

        service(T.plusSeconds(600)).closeSession(7L, SessionStatus.AUTO_CHECKED_OUT);

        verify(em).refresh(s, LockModeType.PESSIMISTIC_WRITE);
        assertThat(lot.getOccupiedSpaces()).isEqualTo(1);
        assertThat(s.getStatus()).isEqualTo(SessionStatus.CHECKED_OUT);
    }
}
