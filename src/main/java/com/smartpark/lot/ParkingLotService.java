package com.smartpark.lot;

import static com.smartpark.common.InputNormalizer.normalize;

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
        String id = normalize(r.lotId());
        if (repo.existsById(id)) {
            throw new ConflictException("Parking lot " + id + " already exists");
        }
        String location = normalize(r.location());
        return LotResponse.from(repo.save(new ParkingLot(id, location, r.capacity(), r.costPerMinute())));
    }

    @Transactional(readOnly = true)
    public LotResponse get(String lotId) {
        return LotResponse.from(getEntity(lotId));
    }

    @Transactional(readOnly = true)
    public ParkingLot getEntity(String lotId) {
        String id = normalize(lotId);
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Parking lot " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(String lotId) {
        ParkingLot l = getEntity(lotId);
        return new AvailabilityResponse(l.getLotId(), l.getCapacity(), l.getOccupiedSpaces(),
                l.getCapacity() - l.getOccupiedSpaces());
    }
}
