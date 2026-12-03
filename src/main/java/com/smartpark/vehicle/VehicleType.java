package com.smartpark.vehicle;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.Locale;

public enum VehicleType {
    CAR, MOTORCYCLE, TRUCK;

    @JsonCreator
    public static VehicleType from(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown vehicle type: " + value);
        }
    }
}
