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
class ConcurrentCheckOutIT {

    private static final int THREADS = 2;

    @Autowired ParkingService service;
    @Autowired ParkingLotRepository lots;
    @Autowired VehicleRepository vehicles;

    @Test
    void parallelCheckOuts_samePlate_releaseSpotOnce() throws Exception {
        lots.save(new ParkingLot("T6-CO", "Main St", 2, new BigDecimal("0.50")));
        vehicles.save(new Vehicle("T6-CO-1", VehicleType.CAR, "Ann Lee"));
        vehicles.save(new Vehicle("T6-CO-2", VehicleType.CAR, "Ann Lee"));
        service.checkIn(new CheckInRequest("T6-CO-1", "T6-CO"));
        service.checkIn(new CheckInRequest("T6-CO-2", "T6-CO"));

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return service.checkOut("T6-CO-1");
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
        assertThat(failures).singleElement().satisfies(t -> assertThat(t)
                .isInstanceOf(ConflictException.class).hasMessage("Vehicle T6-CO-1 is not parked"));
        assertThat(lots.findById("T6-CO").orElseThrow().getOccupiedSpaces()).isEqualTo(1);
    }
}
