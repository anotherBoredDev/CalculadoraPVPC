package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;
import es.iesluisbraille.sostenibilidad.service.LatestPriceProvider;
import es.iesluisbraille.sostenibilidad.service.PvpcPriceProvider;
import es.iesluisbraille.sostenibilidad.service.TokenProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** Adaptador de ESIOS que resuelve el token y crea el cliente en cada consulta. */
public final class EsiosPriceProvider implements PvpcPriceProvider, LatestPriceProvider {
    private final TokenProvider tokenProvider;
    private final Clock clock;

    public EsiosPriceProvider(TokenProvider tokenProvider, Clock clock) {
        this.tokenProvider = Objects.requireNonNull(tokenProvider, "tokenProvider");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Map<Instant, BigDecimal> pricesFor(BillingPeriod period) throws IOException, InterruptedException {
        return client().fetchPricesEuroPerKwh(period);
    }

    @Override
    public LatestPublishedPrice fetchLatestPublishedPrice() throws IOException, InterruptedException {
        return client().fetchLatestPublishedPrice();
    }

    private EsiosClient client() throws IOException {
        return new EsiosClient(tokenProvider.loadToken(), clock);
    }
}
