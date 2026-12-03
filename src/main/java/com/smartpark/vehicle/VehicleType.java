package com.smartpark.vehicle;

import static com.smartpark.common.InputNormalizer.normalize;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum VehicleType {
    CAR, MOTORCYCLE, TRUCK;

    @JsonCreator
    public static VehicleType from(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(normalize(value));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown vehicle type: " + value);
        }
    }
}
