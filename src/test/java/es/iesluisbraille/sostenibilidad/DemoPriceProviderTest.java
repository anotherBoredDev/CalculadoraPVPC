package es.iesluisbraille.sostenibilidad;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DemoPriceProviderTest {
    @Test
    void returnsHourlyPricesForEveryIntervalInMonth() {
        YearMonth month = YearMonth.of(2026, 10);

        var prices = new DemoPriceProvider().pricesFor(month);

        assertEquals(745, prices.size());
        assertEquals(new BigDecimal("0.100"), prices.get(Instant.parse("2026-09-30T22:00:00Z")));
    }
}
