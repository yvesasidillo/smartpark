package com.smartpark;

import static org.assertj.core.api.Assertions.assertThat;

import com.smartpark.lot.ParkingLot;
import com.smartpark.lot.ParkingLotRepository;
import com.smartpark.vehicle.VehicleRepository;
import com.smartpark.vehicle.VehicleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Asserts specific seeded rows only: other ITs add rows to the same shared DB.
@SpringBootTest
class DataLoadIT {

    @Autowired ParkingLotRepository lots;
    @Autowired VehicleRepository vehicles;

    @Test
    void seededLots_present() {
        ParkingLot a = lots.findById("LOT-A").orElseThrow();
        ParkingLot b = lots.findById("LOT-B").orElseThrow();
        ParkingLot c = lots.findById("LOT-C").orElseThrow();

        assertThat(a.getLocation()).isEqualTo("MAKATI");
        assertThat(vehicles.findById("ABC-1234").orElseThrow().getOwnerName()).isEqualTo("JUAN DELA CRUZ");
        assertThat(a.getCapacity()).isEqualTo(5);
        assertThat(b.getCapacity()).isEqualTo(3);
        assertThat(c.getCapacity()).isEqualTo(1);
        assertThat(a.getOccupiedSpaces()).isZero();
        assertThat(b.getOccupiedSpaces()).isZero();
        assertThat(c.getOccupiedSpaces()).isZero();
    }

    @Test
    void seededVehicles_present() {
        assertThat(vehicles.findById("ABC-1234").orElseThrow().getType()).isEqualTo(VehicleType.CAR);
        assertThat(vehicles.findById("MOTO-77").orElseThrow().getType()).isEqualTo(VehicleType.MOTORCYCLE);
        assertThat(vehicles.findById("TRK-9001").orElseThrow().getType()).isEqualTo(VehicleType.TRUCK);
        assertThat(vehicles.findById("XYZ-5678").orElseThrow().getType()).isEqualTo(VehicleType.CAR);
    }
}
