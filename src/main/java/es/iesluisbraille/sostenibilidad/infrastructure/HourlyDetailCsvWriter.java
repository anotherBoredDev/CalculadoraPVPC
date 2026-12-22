package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.service.HourlyDetailWriter;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.format.DateTimeFormatter;

public final class HourlyDetailCsvWriter implements HourlyDetailWriter {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    @Override
    public Path writeNextToInput(Path inputCsv, BillBreakdown breakdown) throws IOException {
        Path directory = inputCsv.toAbsolutePath().getParent();
        String filename = inputCsv.getFileName().toString();
        int extensionPosition = filename.toLowerCase().endsWith(".csv") ? filename.length() - 4 : filename.length();
        String baseName = filename.substring(0, extensionPosition);

        for (int suffix = 1; suffix < 10_000; suffix++) {
            String suffixText = suffix == 1 ? "" : "-" + suffix;
            Path output = directory.resolve(baseName + "-detalle" + suffixText + ".csv");
            try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                writer.write("datetime,consumption_kwh,pvpc_eur_per_kwh,energy_cost_eur");
                writer.newLine();
                for (BillBreakdown.HourlyLine line : breakdown.hourlyLines()) {
                    writer.write(line.timestamp().atZone(BillingPeriod.ZONE).format(TIMESTAMP_FORMAT));
                    writer.write(',');
                    writer.write(line.consumptionKwh().toPlainString());
                    writer.write(',');
                    writer.write(line.priceEuroPerKwh().toPlainString());
                    writer.write(',');
                    writer.write(line.energyCostEuro().toPlainString());
                    writer.newLine();
                }
                return output;
            } catch (java.nio.file.FileAlreadyExistsException ignored) {
                // Preserve previous reports; choose the next available suffix.
            }
        }
        throw new IOException("No se pudo encontrar un nombre libre para guardar el CSV de detalle.");
    }
}
