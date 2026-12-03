package com.smartpark.parking;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingSessionRepository extends JpaRepository<ParkingSession, Long> {

    Optional<ParkingSession> findByVehicleLicensePlateAndStatus(String plate, SessionStatus status);

    List<ParkingSession> findByLotLotIdAndStatusOrderByCheckInTimeAsc(String lotId, SessionStatus status);

    List<ParkingSession> findByStatusAndCheckInTimeBefore(SessionStatus status, Instant cutoff);
}
