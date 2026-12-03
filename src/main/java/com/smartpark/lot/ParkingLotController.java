package com.smartpark.lot;

import com.smartpark.lot.dto.AvailabilityResponse;
import com.smartpark.lot.dto.CreateLotRequest;
import com.smartpark.lot.dto.LotResponse;
import com.smartpark.parking.ParkingService;
import com.smartpark.parking.dto.ParkedVehicleResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lots")
public class ParkingLotController {

    private final ParkingLotService service;
    private final ParkingService parkingService;

    public ParkingLotController(ParkingLotService service, ParkingService parkingService) {
        this.service = service;
        this.parkingService = parkingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LotResponse create(@Valid @RequestBody CreateLotRequest request) {
        return service.register(request);
    }

    @GetMapping("/{lotId}")
    public LotResponse get(@PathVariable String lotId) {
        return service.get(lotId);
    }

    @GetMapping("/{lotId}/availability")
    public AvailabilityResponse availability(@PathVariable String lotId) {
        return service.availability(lotId);
    }

    @GetMapping("/{lotId}/vehicles")
    public List<ParkedVehicleResponse> vehicles(@PathVariable String lotId) {
        return parkingService.parkedVehicles(lotId);
    }
}
