package com.smartpark.lot;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParkingLotRepository extends JpaRepository<ParkingLot, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from ParkingLot l where l.lotId = :lotId")
    Optional<ParkingLot> findByIdForUpdate(@Param("lotId") String lotId);
}
