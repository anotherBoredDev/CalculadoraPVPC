package es.iesluisbraille.sostenibilidad;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoConsoleFlowTest {
    @TempDir
    Path tempDir;

    @Test
    void runsFullConsoleCalculationWithFictionalDemoPrices() throws IOException, InterruptedException {
        YearMonth month = YearMonth.of(2026, 2);
        Path csv = tempDir.resolve("consumo-febrero.csv");
        writeFullMonthCsv(csv, month);
        String input = month + System.lineSeparator()
                + csv + System.lineSeparator()
                + "4,6" + System.lineSeparator()
                + "4,6" + System.lineSeparator();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;

        try (Scanner scanner = new Scanner(input)) {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            Main.run(scanner, true);
        } finally {
            System.setOut(originalOut);
        }

        String result = output.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("MODO DEMOSTRACIÓN"));
        assertTrue(result.contains("Consumo total: 672 kWh"));
        assertTrue(result.contains("Coste de energía PVPC:"));
        assertTrue(result.contains("no incluida"));
    }

    private static void writeFullMonthCsv(Path csv, YearMonth month) throws IOException {
        StringBuilder content = new StringBuilder("datetime,consumption_kwh\n");
        Instant current = month.atDay(1).atStartOfDay(MonthConsumptionValidator.ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(MonthConsumptionValidator.ZONE).toInstant();
        while (current.isBefore(end)) {
            content.append(current.atZone(MonthConsumptionValidator.ZONE).toOffsetDateTime())
                    .append(",1\n");
            current = current.plusSeconds(3600);
        }
        Files.writeString(csv, content, StandardCharsets.UTF_8);
    }
}
