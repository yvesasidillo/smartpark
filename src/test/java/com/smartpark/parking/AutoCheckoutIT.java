package com.smartpark.parking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartpark.lot.ParkingLot;
import com.smartpark.lot.ParkingLotRepository;
import com.smartpark.parking.dto.CheckInRequest;
import com.smartpark.support.AuthHelper;
import com.smartpark.support.MutableClock;
import com.smartpark.vehicle.Vehicle;
import com.smartpark.vehicle.VehicleRepository;
import com.smartpark.vehicle.VehicleType;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// own H2 DB: this context must not drop the tables of the context shared by the other ITs
@SpringBootTest(properties = {
        "smartpark.auto-checkout.interval-ms=3600000",
        "spring.datasource.url=jdbc:h2:mem:autocheckout;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class AutoCheckoutIT {

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock(Instant.parse("2030-01-01T10:00:00Z"));
        }
    }

    @Autowired MutableClock clock;
    @Autowired AutoCheckoutScheduler scheduler;
    @Autowired ParkingService service;
    @Autowired ParkingSessionRepository sessions;
    @Autowired ParkingLotRepository lots;
    @Autowired VehicleRepository vehicles;
    @Autowired MockMvc mvc;

    @BeforeEach
    void clean() {
        // close leftovers so the job's global count only reflects the current test
        sessions.findByStatusAndCheckInTimeBefore(SessionStatus.ACTIVE, Instant.MAX)
                .forEach(s -> service.closeSession(s.getId(), SessionStatus.CHECKED_OUT));
        clock.set(Instant.parse("2030-01-01T10:00:00Z"));
    }

    private Long park(String plate, String lotId, int capacity) {
        if (!lots.existsById(lotId)) {
            lots.save(new ParkingLot(lotId, "Main St", capacity, new BigDecimal("0.50")));
        }
        vehicles.save(new Vehicle(plate, VehicleType.CAR, "Ann Lee"));
        return service.checkIn(new CheckInRequest(plate, lotId)).sessionId();
    }

    @Test
    void overstayedVehicle_isAutoCheckedOut() {
        Long id = park("T7-A-1", "T7-A", 2);
        clock.advance(Duration.ofMinutes(16));

        assertThat(scheduler.removeOverstayedVehicles()).isEqualTo(1);

        ParkingSession s = sessions.findById(id).orElseThrow();
        assertThat(s.getStatus()).isEqualTo(SessionStatus.AUTO_CHECKED_OUT);
        assertThat(s.getCost()).isEqualByComparingTo("8.00");
        assertThat(lots.findById("T7-A").orElseThrow().getOccupiedSpaces()).isZero();
    }

    @Test
    void vehicleUnder15Min_notRemoved() {
        Long id = park("T7-B-1", "T7-B", 2);
        clock.advance(Duration.ofMinutes(14));

        assertThat(scheduler.removeOverstayedVehicles()).isZero();
        assertThat(sessions.findById(id).orElseThrow().getStatus()).isEqualTo(SessionStatus.ACTIVE);
    }

    @Test
    void exactly15Min_notRemoved() {
        Long id = park("T7-C-1", "T7-C", 2);
        clock.advance(Duration.ofMinutes(15));

        assertThat(scheduler.removeOverstayedVehicles()).isZero();
        assertThat(sessions.findById(id).orElseThrow().getStatus()).isEqualTo(SessionStatus.ACTIVE);
    }

    @Test
    void manualCheckOutAfterAuto_returns409AndOccupancyUnchanged() throws Exception {
        park("T7-D-1", "T7-D", 3);
        clock.advance(Duration.ofMinutes(10));
        park("T7-D-2", "T7-D", 3); // still within 15 min when the first one is removed
        clock.advance(Duration.ofMinutes(6));

        assertThat(scheduler.removeOverstayedVehicles()).isEqualTo(1);

        String auth = AuthHelper.bearer(mvc);
        mvc.perform(post("/api/parking/check-out").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"licensePlate\":\"T7-D-1\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/lots/T7-D/availability").header("Authorization", auth))
                .andExpect(jsonPath("$.occupiedSpaces").value(1));
    }
}
