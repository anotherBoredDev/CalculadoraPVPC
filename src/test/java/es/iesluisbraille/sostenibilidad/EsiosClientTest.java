package es.iesluisbraille.sostenibilidad;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
        Instant previous = Instant.parse("2026-12-01T09:00:00Z");
        Instant current = Instant.parse("2026-12-01T10:00:00Z");
        Instant future = Instant.parse("2026-12-01T11:00:00Z");

        var result = EsiosClient.latestAvailablePrice(Map.of(
                previous, new BigDecimal("0.15"),
                current, new BigDecimal("0.20"),
                future, new BigDecimal("0.25")), now);

        assertEquals(current, result.timestamp());
        assertEquals(new BigDecimal("0.20"), result.euroPerKwh());
    }

    @Test
    void requestsMonthlyPricesWithAuthHeaderAndPeninsulaFilter() throws Exception {
        AtomicReference<String> requestCapture = new AtomicReference<>();
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            server.setSoTimeout(5000);
            Thread serverThread = new Thread(() -> respondWithSamplePrices(server, requestCapture));
            serverThread.setDaemon(true);
            serverThread.start();

            var client = new EsiosClient("test-token", URI.create("http://127.0.0.1:" + server.getLocalPort()),
                    HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build());
            Map<Instant, BigDecimal> prices = client.fetchPricesEuroPerKwh(YearMonth.of(2026, 3));
            serverThread.join(5000);

            assertEquals(1, prices.size());
            org.junit.jupiter.api.Assertions.assertTrue(requestCapture.get().contains("GET /indicators/1001?start_date="));
            org.junit.jupiter.api.Assertions.assertTrue(requestCapture.get().contains("geo_ids%5B%5D=8741"));
            org.junit.jupiter.api.Assertions.assertTrue(requestCapture.get().toLowerCase().contains("x-api-key: test-token"));
        }
    }

    private static void respondWithSamplePrices(ServerSocket server, AtomicReference<String> requestCapture) {
        try (Socket socket = server.accept()) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            StringBuilder request = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                request.append(line).append('\n');
            }
            requestCapture.set(request.toString());
            String body = "{\"indicator\":{\"values\":[{\"value\":200.0,\"datetime\":\"2026-03-01T00:00:00.000+01:00\",\"geo_id\":8741}]}}";
            byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
            OutputStream output = socket.getOutputStream();
            output.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " + bodyBytes.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
            output.write(bodyBytes);
            output.flush();
        } catch (IOException exception) {
            requestCapture.set("ERROR: " + exception.getMessage());
        }
    }

    @Test
    void doesNotAllowEmptyToken() {
        assertThrows(IllegalArgumentException.class, () -> new EsiosClient(" "));
    }
}
