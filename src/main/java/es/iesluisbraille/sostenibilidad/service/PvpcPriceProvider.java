package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Fuente de precios PVPC horarios (€/kWh) para un periodo facturado. */
public interface PvpcPriceProvider {
    Map<Instant, BigDecimal> pricesFor(BillingPeriod period) throws IOException, InterruptedException;
}
