package com.smartpark.parking.dto;

import com.smartpark.parking.ParkingSession;
import com.smartpark.vehicle.VehicleType;
import java.time.Instant;

public record ParkedVehicleResponse(String licensePlate, VehicleType type, String ownerName, Instant checkInTime) {
    public static ParkedVehicleResponse from(ParkingSession s) {
        return new ParkedVehicleResponse(s.getVehicle().getLicensePlate(), s.getVehicle().getType(),
                s.getVehicle().getOwnerName(), s.getCheckInTime());
    }
}
