package es.iesluisbraille.sostenibilidad.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public record BillingPeriod(Instant startInclusive, Instant endExclusive) {
    public static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    public static final long INTERVAL_SECONDS = 3600;

    public BillingPeriod {
        if (startInclusive == null || endExclusive == null || !startInclusive.isBefore(endExclusive)) {
            throw new IllegalArgumentException("El periodo de facturación debe tener un inicio anterior al fin.");
        }
        if (startInclusive.getEpochSecond() % INTERVAL_SECONDS != 0 || startInclusive.getNano() != 0
                || endExclusive.getEpochSecond() % INTERVAL_SECONDS != 0 || endExclusive.getNano() != 0) {
            throw new IllegalArgumentException("El periodo debe comenzar y terminar en límites de hora exactos.");
        }
        long intervals = ChronoUnit.HOURS.between(startInclusive, endExclusive);
        if (intervals <= 0) {
            throw new IllegalArgumentException("El periodo debe contener al menos una hora.");
        }
    }

    public LocalDate localStartDate() {
        return startInclusive.atZone(ZONE).toLocalDate();
    }

    public LocalDate localEndDateExclusive() {
        return endExclusive.atZone(ZONE).toLocalDate();
    }

    /** Billing-day count based on the local calendar, avoiding 23/25-hour DST days. */
    public long billingDays() {
        long days = ChronoUnit.DAYS.between(localStartDate(), localEndDateExclusive());
        return Math.max(1, days);
    }

    public long intervalCount() {
        return ChronoUnit.HOURS.between(startInclusive, endExclusive);
    }
}
