package com.smartpark.parking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

public final class CostCalculator {

    private CostCalculator() {}

    /** Started minutes, rounded up, at least 1. */
    public static long minutesParked(Instant in, Instant out) {
        Duration d = Duration.between(in, out);
        long minutes = d.toMinutes();
        if (d.compareTo(Duration.ofMinutes(minutes)) > 0) {
            minutes++;
        }
        return Math.max(1, minutes);
    }

    public static BigDecimal cost(long minutes, BigDecimal perMinute) {
        return perMinute.multiply(BigDecimal.valueOf(minutes)).setScale(2, RoundingMode.HALF_UP);
    }
}
