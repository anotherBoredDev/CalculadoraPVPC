package es.iesluisbraille.sostenibilidad.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Loads versioned, official-source rates packaged with the application. */
public final class OfficialRatesProvider {
    private final List<PowerRate> powerRates;
    private final List<TaxRate> taxRates;

    public OfficialRatesProvider() throws IOException {
        powerRates = loadPowerRates();
        taxRates = loadTaxRates();
    }

    public PowerRate powerRateFor(LocalDate date) throws IOException {
        return powerRates.stream()
                .filter(rate -> rate.appliesOn(date))
                .findFirst()
                .orElseThrow(() -> new IOException("No hay tarifa oficial de potencia configurada para " + date + ". No se extrapola una tarifa de otro periodo."));
    }

    public TaxRate taxRateFor(LocalDate invoiceDate) throws IOException {
        return taxRates.stream()
                .filter(rate -> rate.appliesOn(invoiceDate))
                .findFirst()
                .orElseThrow(() -> new IOException("No hay tipos fiscales configurados para la fecha de emisión " + invoiceDate + "."));
    }

    private static List<PowerRate> loadPowerRates() throws IOException {
        List<PowerRate> rates = new ArrayList<>();
        for (String[] row : readCsv("/power-rates.csv", 4)) {
            rates.add(new PowerRate(LocalDate.parse(row[0]), LocalDate.parse(row[1]),
                    new BigDecimal(row[2]), new BigDecimal(row[3])));
        }
        rates.sort(Comparator.comparing(PowerRate::validFrom));
        ensureNonOverlappingPowerRates(rates);
        return List.copyOf(rates);
    }

    private static List<TaxRate> loadTaxRates() throws IOException {
        List<TaxRate> rates = new ArrayList<>();
        for (String[] row : readCsv("/tax-rates.csv", 5)) {
            rates.add(new TaxRate(LocalDate.parse(row[0]), LocalDate.parse(row[1]),
                    new BigDecimal(row[2]), new BigDecimal(row[3]), new BigDecimal(row[4])));
        }
        rates.sort(Comparator.comparing(TaxRate::validFrom));
        ensureNonOverlappingTaxRates(rates);
        return List.copyOf(rates);
    }

    private static List<String[]> readCsv(String resource, int columns) throws IOException {
        InputStream stream = OfficialRatesProvider.class.getResourceAsStream(resource);
        if (stream == null) {
            throw new IOException("Falta el recurso tarifario " + resource + ".");
        }
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("valid_from")) {
                    continue;
                }
                String[] row = trimmed.split(",", -1);
                if (row.length != columns) {
                    throw new IOException("Formato incorrecto en " + resource + ", línea " + lineNumber + ".");
                }
                rows.add(row);
            }
        } catch (RuntimeException exception) {
            throw new IOException("No se pudieron leer las tarifas oficiales de " + resource + ": " + exception.getMessage(), exception);
        }
        if (rows.isEmpty()) {
            throw new IOException("El recurso tarifario " + resource + " no contiene tarifas.");
        }
        return rows;
    }

    private static void ensureNonOverlappingPowerRates(List<PowerRate> rates) throws IOException {
        for (int i = 0; i < rates.size(); i++) {
            PowerRate current = rates.get(i);
            if (current.validTo().isBefore(current.validFrom()) || current.p1EuroPerKwYear().signum() < 0 || current.p2EuroPerKwYear().signum() < 0) {
                throw new IOException("La tabla de potencia contiene un intervalo o importe no válido.");
            }
            if (i > 0 && !rates.get(i - 1).validTo().isBefore(current.validFrom())) {
                throw new IOException("La tabla de potencia contiene vigencias solapadas.");
            }
        }
    }

    private static void ensureNonOverlappingTaxRates(List<TaxRate> rates) throws IOException {
        for (int i = 0; i < rates.size(); i++) {
            TaxRate current = rates.get(i);
            if (current.validTo().isBefore(current.validFrom()) || current.ieeRate().signum() < 0
                    || current.vatRate().signum() < 0 || current.ieeMinimumEuroPerMwh().signum() < 0) {
                throw new IOException("La tabla fiscal contiene un intervalo o importe no válido.");
            }
            if (i > 0 && !rates.get(i - 1).validTo().isBefore(current.validFrom())) {
                throw new IOException("La tabla fiscal contiene vigencias solapadas.");
            }
        }
    }

    public record PowerRate(LocalDate validFrom, LocalDate validTo,
                             BigDecimal p1EuroPerKwYear, BigDecimal p2EuroPerKwYear) {
        private boolean appliesOn(LocalDate date) {
            return !date.isBefore(validFrom) && !date.isAfter(validTo);
        }
    }

    public record TaxRate(LocalDate validFrom, LocalDate validTo,
                          BigDecimal ieeRate, BigDecimal vatRate, BigDecimal ieeMinimumEuroPerMwh) {
        private boolean appliesOn(LocalDate date) {
            return !date.isBefore(validFrom) && !date.isAfter(validTo);
        }
    }
}
