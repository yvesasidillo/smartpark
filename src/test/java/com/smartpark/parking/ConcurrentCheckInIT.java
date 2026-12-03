package com.smartpark.parking;

import static org.assertj.core.api.Assertions.assertThat;

import com.smartpark.common.ConflictException;
import com.smartpark.lot.ParkingLot;
import com.smartpark.lot.ParkingLotRepository;
import com.smartpark.parking.dto.CheckInRequest;
import com.smartpark.vehicle.Vehicle;
import com.smartpark.vehicle.VehicleRepository;
import com.smartpark.vehicle.VehicleType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ConcurrentCheckInIT {

    private static final int THREADS = 10;

    @Autowired ParkingService service;
    @Autowired ParkingLotRepository lots;
    @Autowired VehicleRepository vehicles;

    @Test
    void parallelCheckIns_lastSpot_exactlyOneWins() throws Exception {
        lots.save(new ParkingLot("T6-CONC", "Main St", 1, new BigDecimal("0.50")));
        for (int i = 0; i < THREADS; i++) {
            vehicles.save(new Vehicle("T6-CC-" + i, VehicleType.CAR, "Ann Lee"));
        }

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            String plate = "T6-CC-" + i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return service.checkIn(new CheckInRequest(plate, "T6-CONC"));
            }));
        }
        ready.await();
        go.countDown();

        int ok = 0;
        List<Throwable> failures = new ArrayList<>();
        for (Future<?> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
                ok++;
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            }
        }
        pool.shutdown();

        assertThat(ok).isEqualTo(1);
        assertThat(failures).hasSize(THREADS - 1).allSatisfy(t -> assertThat(t)
                .isInstanceOf(ConflictException.class).hasMessage("Parking lot T6-CONC is full"));
        assertThat(lots.findById("T6-CONC").orElseThrow().getOccupiedSpaces()).isEqualTo(1);
    }
}
