package es.iesluisbraille.sostenibilidad;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EnergyCostCalculatorTest {
    private final EnergyCostCalculator calculator = new EnergyCostCalculator();

    @Test
    void calculatesHourlyCostAndAllowsNegativePvpcPrices() {
        Instant first = Instant.parse("2026-01-01T00:00:00Z");
        Instant second = first.plusSeconds(3600);
        List<ConsumptionEntry> consumptions = List.of(
                new ConsumptionEntry(first, new BigDecimal("2")),
                new ConsumptionEntry(second, new BigDecimal("1.5")));
        Map<Instant, BigDecimal> prices = Map.of(
                first, new BigDecimal("0.20"),
                second, new BigDecimal("-0.05"));

        var result = calculator.calculate(consumptions, prices);

        assertEquals(new BigDecimal("3.5"), result.totalConsumptionKwh());
        assertEquals(new BigDecimal("0.325"), result.energyCostEuro());
    }

    @Test
    void rejectsPriceMissingForAnInterval() {
        Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");

        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(
                List.of(new ConsumptionEntry(timestamp, BigDecimal.ONE)), Map.of()));
    }
}
