package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvBillingPeriodValidatorTest {
    private final CsvBillingPeriodValidator validator = new CsvBillingPeriodValidator();

    @Test
    void infersExclusiveEndFromLastHourlyRecord() {
        Instant start = Instant.parse("2026-10-02T00:00:00Z");
        var period = validator.validate(List.of(
                new ConsumptionEntry(start, BigDecimal.ONE),
                new ConsumptionEntry(start.plusSeconds(3600), BigDecimal.ONE),
                new ConsumptionEntry(start.plusSeconds(7200), BigDecimal.ONE)));

        assertEquals(start, period.startInclusive());
        assertEquals(start.plusSeconds(10800), period.endExclusive());
        assertEquals(3, period.intervalCount());
    }

    @Test
    void acceptsRepeatedLocalHourWhenOffsetsGiveDistinctInstants() {
        var entries = List.of(
                entry("2026-10-25T01:00:00+02:00"),
                entry("2026-10-25T02:00:00+02:00"),
                entry("2026-10-25T02:00:00+01:00"),
                entry("2026-10-25T03:00:00+01:00"));

        var period = validator.validate(entries);

        assertEquals(4, period.intervalCount());
    }

    @Test
    void rejectsMissingOrOutOfOrderHour() {
        Instant start = Instant.parse("2026-10-02T00:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> validator.validate(List.of(
                new ConsumptionEntry(start, BigDecimal.ONE),
                new ConsumptionEntry(start.plusSeconds(7200), BigDecimal.ONE))));
        assertThrows(IllegalArgumentException.class, () -> validator.validate(List.of(
                new ConsumptionEntry(start.plusSeconds(3600), BigDecimal.ONE),
                new ConsumptionEntry(start, BigDecimal.ONE))));
    }

    private static ConsumptionEntry entry(String value) {
        return new ConsumptionEntry(java.time.OffsetDateTime.parse(value).toInstant(), BigDecimal.ONE);
    }
}
