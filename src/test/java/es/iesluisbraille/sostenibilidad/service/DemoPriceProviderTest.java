package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DemoPriceProviderTest {
    @Test
    void buildsDeterministicHourlyPricesForTheRequestedPeriod() {
        // 2026-02-01 is CET (UTC+1) in Europe/Madrid, so 00:00Z is local hour 01:00.
        Instant start = Instant.parse("2026-02-01T00:00:00Z");
        BillingPeriod period = new BillingPeriod(start, start.plusSeconds(3 * 3600));
        Map<Instant, BigDecimal> prices = new DemoPriceProvider().pricesFor(period);

        assertEquals(3, prices.size());
        assertEquals(new BigDecimal("0.105"), prices.get(start));
        assertEquals(new BigDecimal("0.110"), prices.get(start.plusSeconds(3600)));
        assertEquals(new BigDecimal("0.115"), prices.get(start.plusSeconds(7200)));
    }
}
