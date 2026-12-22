package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Traduce la respuesta JSON de ESIOS a precios horarios peninsulares en €/kWh. */
final class EsiosResponseParser {
    private static final int PENINSULA_GEO_ID = 8741;
    private static final BigDecimal MWH_TO_KWH = BigDecimal.valueOf(1000);

    private EsiosResponseParser() {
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

    static LatestPublishedPrice latestAvailablePrice(Map<Instant, BigDecimal> prices, Instant now) throws IOException {
        return prices.entrySet().stream()
                .filter(entry -> !entry.getKey().isAfter(now))
                .max(Map.Entry.comparingByKey())
                .map(entry -> new LatestPublishedPrice(entry.getKey(), entry.getValue()))
                .orElseThrow(() -> new IOException("ESIOS no ha publicado todavía un precio PVPC para la hora actual."));
    }

    private static Instant parseTimestamp(String timestamp) {
        try {
            return OffsetDateTime.parse(timestamp).toInstant();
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
}
