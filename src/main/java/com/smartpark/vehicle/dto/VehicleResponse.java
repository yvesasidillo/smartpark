package com.smartpark.vehicle.dto;

import com.smartpark.vehicle.Vehicle;
import com.smartpark.vehicle.VehicleType;

public record VehicleResponse(String licensePlate, VehicleType type, String ownerName) {
    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(v.getLicensePlate(), v.getType(), v.getOwnerName());
    }
}
