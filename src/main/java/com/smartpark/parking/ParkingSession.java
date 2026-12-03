package com.smartpark.parking;

import com.smartpark.lot.ParkingLot;
import com.smartpark.vehicle.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "parking_session")
public class ParkingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_license_plate", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lot_id", nullable = false)
    private ParkingLot lot;

    @Column(nullable = false)
    private Instant checkInTime;

    private Instant checkOutTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    private long minutesParked;

    @Column(precision = 10, scale = 2)
    private BigDecimal cost;

    protected ParkingSession() {}

    public ParkingSession(Vehicle vehicle, ParkingLot lot, Instant checkInTime) {
        this.vehicle = vehicle;
        this.lot = lot;
        this.checkInTime = checkInTime;
        this.status = SessionStatus.ACTIVE;
    }

    public void close(Instant checkOutTime, long minutesParked, BigDecimal cost, SessionStatus finalStatus) {
        this.checkOutTime = checkOutTime;
        this.minutesParked = minutesParked;
        this.cost = cost;
        this.status = finalStatus;
    }

    public Long getId() { return id; }
    public Vehicle getVehicle() { return vehicle; }
    public ParkingLot getLot() { return lot; }
    public Instant getCheckInTime() { return checkInTime; }
    public Instant getCheckOutTime() { return checkOutTime; }
    public SessionStatus getStatus() { return status; }
    public long getMinutesParked() { return minutesParked; }
    public BigDecimal getCost() { return cost; }
}
