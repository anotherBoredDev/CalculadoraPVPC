package es.iesluisbraille.sostenibilidad.infrastructure;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class EsiosClientTest {
    @Test
    void parsesPeninsularPricesAndConvertsEuroPerMwhToEuroPerKwh() throws IOException {
        String json = """
                {"indicator":{"values":[
                  {"value":223.51,"datetime":"2026-12-01T00:00:00.000+01:00","geo_id":8741},
                  {"value":999.0,"datetime":"2026-12-01T00:00:00.000+01:00","geo_id":8742},
                  {"value":194.71,"datetime":"2026-12-01T01:00:00.000+01:00","geo_id":8741}
                ]}}
                """;
        Map<Instant, BigDecimal> prices = EsiosClient.parsePrices(json);
        assertEquals(2, prices.size());
        assertEquals(new BigDecimal("0.22351"), prices.get(Instant.parse("2026-11-30T23:00:00Z")));
        assertEquals(new BigDecimal("0.19471"), prices.get(Instant.parse("2026-12-01T00:00:00Z")));
    }

    @Test
    void rejectsResponseWithoutValues() {
        assertThrows(IOException.class, () -> EsiosClient.parsePrices("{\"indicator\":{\"values\":[]}}"));
    }

    @Test
    void selectsMostRecentPublishedHourAndIgnoresFuturePrices() throws IOException {
        Instant now = Instant.parse("2026-12-01T10:35:00Z");
        var result = EsiosClient.latestAvailablePrice(Map.of(
                Instant.parse("2026-12-01T09:00:00Z"), new BigDecimal("0.15"),
                Instant.parse("2026-12-01T10:00:00Z"), new BigDecimal("0.20"),
                Instant.parse("2026-12-01T11:00:00Z"), new BigDecimal("0.25")), now);
        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), result.timestamp());
        assertEquals(new BigDecimal("0.20"), result.euroPerKwh());
    }

    @Test
    void doesNotAllowEmptyToken() {
        assertThrows(IllegalArgumentException.class, () -> new EsiosClient(" "));
    }
}
