package com.smartpark.lot;

import com.smartpark.common.ConflictException;
import com.smartpark.common.NotFoundException;
import com.smartpark.lot.dto.AvailabilityResponse;
import com.smartpark.lot.dto.CreateLotRequest;
import com.smartpark.lot.dto.LotResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParkingLotService {

    private final ParkingLotRepository repo;

    public ParkingLotService(ParkingLotRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public LotResponse register(CreateLotRequest r) {
        if (repo.existsById(r.lotId())) {
            throw new ConflictException("Parking lot " + r.lotId() + " already exists");
        }
        return LotResponse.from(repo.save(new ParkingLot(r.lotId(), r.location(), r.capacity(), r.costPerMinute())));
    }

    @Transactional(readOnly = true)
    public LotResponse get(String lotId) {
        return LotResponse.from(getEntity(lotId));
    }

    @Transactional(readOnly = true)
    public ParkingLot getEntity(String lotId) {
        return repo.findById(lotId).orElseThrow(() -> new NotFoundException("Parking lot " + lotId + " not found"));
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(String lotId) {
        ParkingLot l = getEntity(lotId);
        return new AvailabilityResponse(l.getLotId(), l.getCapacity(), l.getOccupiedSpaces(),
                l.getCapacity() - l.getOccupiedSpaces());
    }
}
