package com.smartpark.parking;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CostCalculatorTest {

    private static final Instant T = Instant.parse("2026-01-01T10:00:00Z");

    private static long minutes(long seconds) {
        return CostCalculator.minutesParked(T, T.plusSeconds(seconds));
    }

    @Test
    void minutesParked_roundsUpWithMinimumOne() {
        assertThat(minutes(0)).isEqualTo(1);
        assertThat(minutes(59)).isEqualTo(1);
        assertThat(minutes(60)).isEqualTo(1);
        assertThat(minutes(61)).isEqualTo(2);
        assertThat(minutes(15 * 60)).isEqualTo(15);
    }

    @Test
    void cost_multipliesAndScalesTo2() {
        assertThat(CostCalculator.cost(3, new BigDecimal("2.00"))).isEqualTo(new BigDecimal("6.00"));
    }

    @Test
    void cost_roundsHalfUp() {
        assertThat(CostCalculator.cost(1, new BigDecimal("1.505"))).isEqualTo(new BigDecimal("1.51"));
    }
}
