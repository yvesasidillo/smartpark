package com.smartpark.lot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import com.smartpark.common.ConflictException;
import com.smartpark.lot.dto.CreateLotRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ParkingLotServiceTest {

    @Test
    void occupy_whenFull_throwsConflict() {
        ParkingLot lot = new ParkingLot("L1", "x", 1, new BigDecimal("1.00"));
        lot.occupy();
        assertThat(lot.isFull()).isTrue();
        assertThatThrownBy(lot::occupy).isInstanceOf(ConflictException.class)
                .hasMessage("Parking lot L1 is full");
    }

    @Test
    void release_atZero_staysZero() {
        ParkingLot lot = new ParkingLot("L1", "x", 2, new BigDecimal("1.00"));
        lot.release();
        assertThat(lot.getOccupiedSpaces()).isZero();
    }

    @Test
    void register_duplicate_throwsConflict() {
        ParkingLotRepository repo = mock(ParkingLotRepository.class);
        when(repo.existsById("L1")).thenReturn(true);
        ParkingLotService service = new ParkingLotService(repo);
        assertThatThrownBy(() -> service.register(new CreateLotRequest("L1", "x", 5, new BigDecimal("1.00"))))
                .isInstanceOf(ConflictException.class);
        verify(repo, never()).save(any());
    }
}
