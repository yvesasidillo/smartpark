package com.smartpark.parking;

import com.smartpark.config.SmartParkProperties;
import com.smartpark.parking.dto.CheckOutResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "smartpark.auto-checkout", name = "enabled", havingValue = "true",
        matchIfMissing = true)
public class AutoCheckoutScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutoCheckoutScheduler.class);

    private final ParkingSessionRepository sessions;
    private final ParkingService parkingService;
    private final SmartParkProperties props;
    private final Clock clock;

    public AutoCheckoutScheduler(ParkingSessionRepository sessions, ParkingService parkingService,
                                 SmartParkProperties props, Clock clock) {
        this.sessions = sessions;
        this.parkingService = parkingService;
        this.props = props;
        this.clock = clock;
    }

    /** Not transactional on purpose: each close is its own transaction through the ParkingService proxy. */
    @Scheduled(fixedDelayString = "${smartpark.auto-checkout.interval-ms:60000}")
    public int removeOverstayedVehicles() {
        Instant cutoff = clock.instant().minus(props.autoCheckout().maxMinutes(), ChronoUnit.MINUTES);
        int removed = 0;
        for (ParkingSession s : sessions.findByStatusAndCheckInTimeBefore(SessionStatus.ACTIVE, cutoff)) {
            try {
                CheckOutResponse r = parkingService.closeSession(s.getId(), SessionStatus.AUTO_CHECKED_OUT);
                if (r.status() == SessionStatus.AUTO_CHECKED_OUT) { // else closed manually in between
                    removed++;
                    log.info("Auto-checked-out {} from lot {}: {} min, cost {}", r.licensePlate(), r.lotId(),
                            r.minutesParked(), r.cost());
                }
            } catch (RuntimeException e) {
                log.error("Auto-checkout of session {} failed", s.getId(), e);
            }
        }
        return removed;
    }
}
