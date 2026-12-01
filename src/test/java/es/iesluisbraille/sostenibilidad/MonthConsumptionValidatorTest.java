package es.iesluisbraille.sostenibilidad;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MonthConsumptionValidatorTest {
    private final MonthConsumptionValidator validator = new MonthConsumptionValidator();

    @Test
    void acceptsMonthWithSpringClockChange() {
        List<ConsumptionEntry> entries = entriesFor(YearMonth.of(2026, 3));

        validator.validate(YearMonth.of(2026, 3), entries);

        assertEquals(743, entries.size());
    }

    @Test
    void acceptsMonthWithAutumnRepeatedHour() {
        List<ConsumptionEntry> entries = entriesFor(YearMonth.of(2026, 10));

        validator.validate(YearMonth.of(2026, 10), entries);

        assertEquals(745, entries.size());
    }

    @Test
    void rejectsMissingInterval() {
        List<ConsumptionEntry> entries = new ArrayList<>(entriesFor(YearMonth.of(2026, 2)));
        entries.removeFirst();

        assertThrows(IllegalArgumentException.class, () -> validator.validate(YearMonth.of(2026, 2), entries));
    }

    private static List<ConsumptionEntry> entriesFor(YearMonth month) {
        Instant current = month.atDay(1).atStartOfDay(MonthConsumptionValidator.ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(MonthConsumptionValidator.ZONE).toInstant();
        List<ConsumptionEntry> entries = new ArrayList<>();
        while (current.isBefore(end)) {
            entries.add(new ConsumptionEntry(current, BigDecimal.ONE));
            current = current.plusSeconds(3600);
        }
        return entries;
    }
}
