package com.smartpark.parking.dto;

import com.smartpark.parking.ParkingSession;
import com.smartpark.parking.SessionStatus;
import java.time.Instant;

public record SessionResponse(Long sessionId, String licensePlate, String lotId, Instant checkInTime,
                              SessionStatus status) {
    public static SessionResponse from(ParkingSession s) {
        return new SessionResponse(s.getId(), s.getVehicle().getLicensePlate(), s.getLot().getLotId(),
                s.getCheckInTime(), s.getStatus());
    }
}
