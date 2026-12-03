package com.smartpark.parking;

import com.smartpark.parking.dto.CheckInRequest;
import com.smartpark.parking.dto.CheckOutRequest;
import com.smartpark.parking.dto.CheckOutResponse;
import com.smartpark.parking.dto.SessionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    private final ParkingService service;

    public ParkingController(ParkingService service) {
        this.service = service;
    }

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse checkIn(@Valid @RequestBody CheckInRequest request) {
        return service.checkIn(request);
    }

    @PostMapping("/check-out")
    public CheckOutResponse checkOut(@Valid @RequestBody CheckOutRequest request) {
        return service.checkOut(request.licensePlate());
    }
}
