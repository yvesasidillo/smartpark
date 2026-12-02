package com.smartpark.lot;

import com.smartpark.lot.dto.AvailabilityResponse;
import com.smartpark.lot.dto.CreateLotRequest;
import com.smartpark.lot.dto.LotResponse;
import jakarta.validation.Valid;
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

    public ParkingLotController(ParkingLotService service) {
        this.service = service;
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
}
