package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EsiosClient {
    private static final String INDICATOR_ID = "1001";
    private static final int PENINSULA_GEO_ID = 8741;
    private static final BigDecimal MWH_TO_KWH = BigDecimal.valueOf(1000);
    private static final DateTimeFormatter QUERY_DATE_FORMAT = DateTimeFormatter.ISO_INSTANT;

    private final String token;
    private final URI apiBase;
    private final HttpClient httpClient;

    public EsiosClient(String token) {
        this(token, URI.create("https://api.esios.ree.es"), HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build());
    }

    EsiosClient(String token, URI apiBase, HttpClient httpClient) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("No se encontró el token de ESIOS. Configúralo en .env como ESIOS_TOKEN=tu_token.");
        }
        this.token = token.trim();
        this.apiBase = apiBase;
        this.httpClient = httpClient;
    }

    public Map<Instant, BigDecimal> fetchPricesEuroPerKwh(YearMonth month) throws IOException, InterruptedException {
        Instant start = month.atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        Instant endExclusive = month.plusMonths(1).atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        return fetchPricesEuroPerKwh(new BillingPeriod(start, endExclusive));
    }

    public Map<Instant, BigDecimal> fetchPricesEuroPerKwh(BillingPeriod period) throws IOException, InterruptedException {
        Instant inclusiveEnd = period.endExclusive().minusSeconds(1);
        String query = "start_date=" + encode(QUERY_DATE_FORMAT.format(period.startInclusive()))
                + "&end_date=" + encode(QUERY_DATE_FORMAT.format(inclusiveEnd))
                + "&geo_ids%5B%5D=" + PENINSULA_GEO_ID;
        return fetchPrices(query);
    }

    public HourlyPrice fetchLatestAvailablePrice() throws IOException, InterruptedException {
        Map<Instant, BigDecimal> prices = fetchPrices("geo_ids%5B%5D=" + PENINSULA_GEO_ID);
        return latestAvailablePrice(prices, Instant.now());
    }

    static HourlyPrice latestAvailablePrice(Map<Instant, BigDecimal> prices, Instant now) throws IOException {
        return prices.entrySet().stream()
                .filter(entry -> !entry.getKey().isAfter(now))
                .max(Map.Entry.comparingByKey())
                .map(entry -> new HourlyPrice(entry.getKey(), entry.getValue()))
                .orElseThrow(() -> new IOException("ESIOS no ha publicado todavía un precio PVPC para la hora actual."));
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

    public record HourlyPrice(Instant timestamp, BigDecimal euroPerKwh) {
    }

    static Map<Instant, BigDecimal> parsePrices(String json) throws IOException {
        try {
            Object rootValue = JsonParser.parse(json);
            Map<String, Object> root = asObject(rootValue, "raíz JSON");
            Map<String, Object> indicator = asObject(root.get("indicator"), "indicator");
            List<Object> values = asArray(indicator.get("values"), "indicator.values");
            Map<Instant, BigDecimal> prices = new HashMap<>();
            for (Object value : values) {
                Map<String, Object> priceRow = asObject(value, "fila de precio");
                Object geoIdValue = priceRow.get("geo_id");
                if (geoIdValue == null || new BigDecimal(geoIdValue.toString()).intValue() != PENINSULA_GEO_ID) {
                    continue;
                }
                Instant timestamp = parseTimestamp(stringValue(priceRow.get("datetime"), "datetime"));
                BigDecimal euroPerMwh = new BigDecimal(valueAsString(priceRow.get("value"), "value"));
                BigDecimal euroPerKwh = euroPerMwh.divide(MWH_TO_KWH);
                if (prices.putIfAbsent(timestamp, euroPerKwh) != null) {
                    throw new IOException("ESIOS devolvió dos precios peninsulares para el intervalo " + timestamp + ".");
                }
            }
            if (prices.isEmpty()) {
                throw new IOException("ESIOS no devolvió precios PVPC para la península en el periodo solicitado.");
            }
            return Map.copyOf(prices);
        } catch (IllegalArgumentException exception) {
            throw new IOException("La respuesta de ESIOS no tiene el formato esperado: " + exception.getMessage(), exception);
        }
    }

    private static Instant parseTimestamp(String timestamp) {
        try {
            return java.time.OffsetDateTime.parse(timestamp).toInstant();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("fecha/hora no válida: " + timestamp, exception);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asObject(Object value, String field) {
        if (!(value instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("Se esperaba un objeto en " + field + ".");
        }
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asArray(Object value, String field) {
        if (!(value instanceof List<?>)) {
            throw new IllegalArgumentException("Se esperaba una lista en " + field + ".");
        }
        return (List<Object>) value;
    }

    private static String stringValue(Object value, String field) {
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Falta el valor " + field + ".");
        }
        return text;
    }

    private static String valueAsString(Object value, String field) {
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new IllegalArgumentException("Falta el valor numérico " + field + ".");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
