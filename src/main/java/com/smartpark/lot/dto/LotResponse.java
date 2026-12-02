package com.smartpark.lot.dto;

import com.smartpark.lot.ParkingLot;
import java.math.BigDecimal;

public record LotResponse(String lotId, String location, int capacity, int occupiedSpaces,
                          int availableSpaces, BigDecimal costPerMinute) {
    public static LotResponse from(ParkingLot l) {
        return new LotResponse(l.getLotId(), l.getLocation(), l.getCapacity(), l.getOccupiedSpaces(),
                l.getCapacity() - l.getOccupiedSpaces(), l.getCostPerMinute());
    }
}
