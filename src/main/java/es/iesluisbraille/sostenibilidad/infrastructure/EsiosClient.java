package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;
import es.iesluisbraille.sostenibilidad.service.LatestPriceProvider;
import es.iesluisbraille.sostenibilidad.service.PvpcPriceProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class EsiosClient implements PvpcPriceProvider, LatestPriceProvider {
    private static final String INDICATOR_ID = "1001";
    private static final int PENINSULA_GEO_ID = 8741;
    private static final DateTimeFormatter QUERY_DATE_FORMAT = DateTimeFormatter.ISO_INSTANT;

    private final String token;
    private final URI apiBase;
    private final HttpClient httpClient;
    private final Clock clock;

    public EsiosClient(String token) {
        this(token, Clock.systemUTC());
    }

    public EsiosClient(String token, Clock clock) {
        this(token, URI.create("https://api.esios.ree.es"), HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build(), clock);
    }

    EsiosClient(String token, URI apiBase, HttpClient httpClient) {
        this(token, apiBase, httpClient, Clock.systemUTC());
    }

    EsiosClient(String token, URI apiBase, HttpClient httpClient, Clock clock) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("No se encontró el token de ESIOS. Configúralo en .env como ESIOS_TOKEN=tu_token.");
        }
        this.token = token.trim();
        this.apiBase = apiBase;
        this.httpClient = httpClient;
        this.clock = clock;
    }

    public Map<Instant, BigDecimal> fetchPricesEuroPerKwh(YearMonth month) throws IOException, InterruptedException {
        Instant start = month.atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        Instant endExclusive = month.plusMonths(1).atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        return fetchPricesEuroPerKwh(new BillingPeriod(start, endExclusive));
    }

    @Override
    public Map<Instant, BigDecimal> pricesFor(BillingPeriod period) throws IOException, InterruptedException {
        return fetchPricesEuroPerKwh(period);
    }

    public Map<Instant, BigDecimal> fetchPricesEuroPerKwh(BillingPeriod period) throws IOException, InterruptedException {
        Instant inclusiveEnd = period.endExclusive().minusSeconds(1);
        String query = "start_date=" + encode(QUERY_DATE_FORMAT.format(period.startInclusive()))
                + "&end_date=" + encode(QUERY_DATE_FORMAT.format(inclusiveEnd))
                + "&geo_ids%5B%5D=" + PENINSULA_GEO_ID;
        return fetchPrices(query);
    }

    @Override
    public LatestPublishedPrice fetchLatestPublishedPrice() throws IOException, InterruptedException {
        Map<Instant, BigDecimal> prices = fetchPrices("geo_ids%5B%5D=" + PENINSULA_GEO_ID);
        return latestAvailablePrice(prices, Instant.now(clock));
    }

    static LatestPublishedPrice latestAvailablePrice(Map<Instant, BigDecimal> prices, Instant now) throws IOException {
        return EsiosResponseParser.latestAvailablePrice(prices, now);
    }

    static Map<Instant, BigDecimal> parsePrices(String json) throws IOException {
        return EsiosResponseParser.parsePrices(json);
    }

    private Map<Instant, BigDecimal> fetchPrices(String query) throws IOException, InterruptedException {
        URI endpoint = URI.create(apiBase.toString().replaceAll("/$", "") + "/indicators/" + INDICATOR_ID + "?" + query);
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(45))
                .header("Accept", "application/json; application/vnd.esios-api-v1+json")
                .header("x-api-key", token)
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String explanation = response.statusCode() == 401 || response.statusCode() == 403
                    ? "Revisa que el token ESIOS configurado en .env sea válido."
                    : "Comprueba la conexión o inténtalo más tarde.";
            throw new IOException("ESIOS respondió HTTP " + response.statusCode() + ". " + explanation);
        }
        return parsePrices(response.body());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
