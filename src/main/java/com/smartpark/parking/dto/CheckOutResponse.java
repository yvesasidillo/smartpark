package com.smartpark.parking.dto;

import com.smartpark.parking.ParkingSession;
import com.smartpark.parking.SessionStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record CheckOutResponse(Long sessionId, String licensePlate, String lotId, Instant checkInTime,
                               Instant checkOutTime, long minutesParked, BigDecimal costPerMinute,
                               BigDecimal cost, SessionStatus status) {
    public static CheckOutResponse from(ParkingSession s) {
        return new CheckOutResponse(s.getId(), s.getVehicle().getLicensePlate(), s.getLot().getLotId(),
                s.getCheckInTime(), s.getCheckOutTime(), s.getMinutesParked(), s.getLot().getCostPerMinute(),
                s.getCost(), s.getStatus());
    }
}
