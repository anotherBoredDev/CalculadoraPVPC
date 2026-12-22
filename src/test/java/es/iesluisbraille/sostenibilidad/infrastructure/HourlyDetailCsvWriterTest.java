package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HourlyDetailCsvWriterTest {
    @TempDir
    Path tempDir;

    @Test
    void writesDetailAndDoesNotOverwritePreviousReport() throws Exception {
        Path input = tempDir.resolve("consumo.csv");
        Files.writeString(input, "test input");
        Instant timestamp = Instant.parse("2026-10-02T00:00:00Z");
        BillingPeriod period = new BillingPeriod(timestamp, timestamp.plusSeconds(3600));
        var line = new BillBreakdown.HourlyLine(timestamp, BigDecimal.ONE,
                new BigDecimal("0.2"), new BigDecimal("0.2"));
        BillBreakdown bill = new BillBreakdown(period, LocalDate.of(2026, 10, 5), 1,
                BigDecimal.ONE, new BigDecimal("0.20"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.0511269632"),
                new BigDecimal("0.04"), new BigDecimal("0.21"), new BigDecimal("0.24"), List.of(line));
        HourlyDetailCsvWriter writer = new HourlyDetailCsvWriter();

        Path first = writer.writeNextToInput(input, bill);
        String original = Files.readString(first);
        Path second = writer.writeNextToInput(input, bill);

        assertEquals("consumo-detalle.csv", first.getFileName().toString());
        assertEquals("consumo-detalle-2.csv", second.getFileName().toString());
        assertEquals(original, Files.readString(first));
        assertTrue(original.contains("datetime,consumption_kwh,pvpc_eur_per_kwh,energy_cost_eur"));
    }
}
