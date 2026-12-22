package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/** Precios ficticios para probar el flujo completo sin credenciales de ESIOS. */
public final class DemoPriceProvider implements PvpcPriceProvider {
    private static final long BASE_EUR_PER_MWH = 100L;
    private static final long HOURLY_STEP_EUR_PER_MWH = 5L;

    public Map<Instant, BigDecimal> pricesFor(YearMonth month) {
        Instant start = month.atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        return pricesFor(new BillingPeriod(start, end));
    }

    @Override
    public Map<Instant, BigDecimal> pricesFor(BillingPeriod period) {
        Map<Instant, BigDecimal> prices = new LinkedHashMap<>();
        for (Instant interval = period.startInclusive(); interval.isBefore(period.endExclusive());
             interval = interval.plusSeconds(BillingPeriod.INTERVAL_SECONDS)) {
            int hour = interval.atZone(BillingPeriod.ZONE).getHour();
            BigDecimal eurosPerMwh = BigDecimal.valueOf(BASE_EUR_PER_MWH + hour * HOURLY_STEP_EUR_PER_MWH);
            prices.put(interval, eurosPerMwh.movePointLeft(3));
        }
        return Map.copyOf(prices);
    }
}
