package com.smartpark.lot;

import com.smartpark.common.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;

@Entity
@Table(name = "parking_lot")
public class ParkingLot {

    @Id
    @Column(length = 50)
    private String lotId;

    @Column(nullable = false)
    private String location;

    private int capacity;

    private int occupiedSpaces;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal costPerMinute;

    @Version
    private Long version;

    protected ParkingLot() {}

    public ParkingLot(String lotId, String location, int capacity, BigDecimal costPerMinute) {
        this.lotId = lotId;
        this.location = location;
        this.capacity = capacity;
        this.costPerMinute = costPerMinute;
    }

    public boolean isFull() {
        return occupiedSpaces >= capacity;
    }

    public void occupy() {
        if (isFull()) {
            throw new ConflictException("Parking lot " + lotId + " is full");
        }
        occupiedSpaces++;
    }

    public void release() {
        if (occupiedSpaces > 0) {
            occupiedSpaces--;
        }
    }

    public String getLotId() { return lotId; }
    public String getLocation() { return location; }
    public int getCapacity() { return capacity; }
    public int getOccupiedSpaces() { return occupiedSpaces; }
    public BigDecimal getCostPerMinute() { return costPerMinute; }
    public Long getVersion() { return version; }
}
