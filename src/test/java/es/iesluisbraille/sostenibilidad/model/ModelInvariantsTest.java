package es.iesluisbraille.sostenibilidad.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelInvariantsTest {
    private static final Instant START = Instant.parse("2026-10-02T00:00:00Z");
    private static final BillingPeriod PERIOD = new BillingPeriod(START, START.plusSeconds(3600));

    @Test
    void protectsBreakdownAndResultFromNullsAndMutableLists() {
        List<BillBreakdown.HourlyLine> lines = new ArrayList<>();
        lines.add(new BillBreakdown.HourlyLine(START, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
        BillBreakdown bill = new BillBreakdown(PERIOD, LocalDate.of(2026, 11, 5), 1,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, lines);
        lines.clear();

        assertEquals(1, bill.hourlyLines().size());
        assertThrows(UnsupportedOperationException.class, () -> bill.hourlyLines().clear());
        assertThrows(IllegalArgumentException.class, () -> new BillBreakdown(PERIOD, LocalDate.of(2026, 11, 5), 0,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, List.of()));
        assertThrows(NullPointerException.class,
                () -> new CalculationResult(null, Path.of("detalle.csv"), PricingMode.REAL_ESIOS));
        assertThrows(NullPointerException.class,
                () -> new BillBreakdown.HourlyLine(START, null, BigDecimal.ONE, BigDecimal.ZERO));
        assertThrows(NullPointerException.class, () -> new BillBreakdown(PERIOD, null, 1,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, List.of()));
    }

    @Test
    void validatesVersionedRateRanges() {
        assertThrows(IllegalArgumentException.class, () -> new PowerRate(
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 1, 1), BigDecimal.ZERO, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new TaxRate(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("-0.1"), BigDecimal.ONE, BigDecimal.ZERO));
    }
}
