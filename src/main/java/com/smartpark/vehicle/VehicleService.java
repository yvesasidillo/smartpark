package com.smartpark.vehicle;

import static com.smartpark.common.InputNormalizer.normalize;

import com.smartpark.common.ConflictException;
import com.smartpark.common.NotFoundException;
import com.smartpark.vehicle.dto.CreateVehicleRequest;
import com.smartpark.vehicle.dto.VehicleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {

    private final VehicleRepository repo;

    public VehicleService(VehicleRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public VehicleResponse register(CreateVehicleRequest r) {
        String plate = normalize(r.licensePlate());
        if (repo.existsById(plate)) {
            throw new ConflictException("Vehicle " + plate + " already exists");
        }
        return VehicleResponse.from(repo.save(new Vehicle(plate, r.type(), normalize(r.ownerName()))));
    }

    @Transactional(readOnly = true)
    public VehicleResponse get(String plate) {
        return VehicleResponse.from(getEntity(plate));
    }

    @Transactional(readOnly = true)
    public Vehicle getEntity(String plate) {
        String p = normalize(plate);
        return repo.findById(p).orElseThrow(() -> new NotFoundException("Vehicle " + p + " not found"));
    }
}
