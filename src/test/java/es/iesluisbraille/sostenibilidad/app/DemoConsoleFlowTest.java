package es.iesluisbraille.sostenibilidad.app;

import es.iesluisbraille.sostenibilidad.controller.console.ConsoleController;
import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.PricingMode;
import es.iesluisbraille.sostenibilidad.view.console.ConsoleView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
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
    void runsFullConsoleBillWithFictionalDemoPrices() throws IOException, InterruptedException {
        YearMonth month = YearMonth.of(2026, 2);
        Path csv = tempDir.resolve("consumo-febrero.csv");
        writeFullMonthCsv(csv, month);
        String input = csv + System.lineSeparator()
                + "4.6" + System.lineSeparator()
                + "4.6" + System.lineSeparator()
                + "n" + System.lineSeparator()
                + "2026-02-28" + System.lineSeparator();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;

        try (Scanner scanner = new Scanner(input)) {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            BillBreakdown bill = new ConsoleController(AppDependencies.createService(), new ConsoleView())
                    .runBillFlow(scanner, PricingMode.DEMO_FICTICIO);
            assertTrue(bill.totalEuro().signum() > 0);
        } finally {
            System.setOut(originalOut);
        }

        String result = output.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("MODO DEMOSTRACIÓN"));
        assertTrue(result.contains("Intervalos horarios: 672"));
        assertTrue(result.contains("Consumo total: 672 kWh"));
        assertTrue(result.contains("Término de energía PVPC:"));
        assertTrue(result.contains("Término de potencia P1:"));
        assertTrue(result.contains("Impuesto eléctrico"));
        assertTrue(result.contains("IVA"));
        assertTrue(result.contains("TOTAL ESTIMADO:"));
        assertTrue(Files.exists(tempDir.resolve("consumo-febrero-detalle.csv")));
    }

    private static void writeFullMonthCsv(Path csv, YearMonth month) throws IOException {
        StringBuilder content = new StringBuilder("datetime,consumption_kwh\n");
        Instant current = month.atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(BillingPeriod.ZONE).toInstant();
        while (current.isBefore(end)) {
            content.append(current.atZone(BillingPeriod.ZONE).toOffsetDateTime())
                    .append(",1\n");
            current = current.plusSeconds(3600);
        }
        Files.writeString(csv, content, StandardCharsets.UTF_8);
    }
}
