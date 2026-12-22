package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/** Precios ficticios para probar el flujo completo sin credenciales de ESIOS. */
public final class DemoPriceProvider {
    public Map<Instant, BigDecimal> pricesFor(YearMonth month) {
        Instant start = month.atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        return pricesFor(new BillingPeriod(start, end));
    }

    public Map<Instant, BigDecimal> pricesFor(BillingPeriod period) {
        Map<Instant, BigDecimal> prices = new LinkedHashMap<>();
        for (Instant interval = period.startInclusive(); interval.isBefore(period.endExclusive()); interval = interval.plusSeconds(3600)) {
            int hour = interval.atZone(BillingPeriod.ZONE).getHour();
            BigDecimal eurosPerMwh = BigDecimal.valueOf(100L + hour * 5L);
            prices.put(interval, eurosPerMwh.movePointLeft(3));
        }
        return Map.copyOf(prices);
    }
}
