package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.PowerRate;
import es.iesluisbraille.sostenibilidad.model.TaxRate;
import es.iesluisbraille.sostenibilidad.model.VersionedRate;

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
import java.util.function.Function;

/** Tarifas y tipos oficiales versionados, empaquetados con la aplicación. */
public final class OfficialRatesProvider implements RatesProvider {
    private static final String POWER_RATES_RESOURCE = "/power-rates.csv";
    private static final String TAX_RATES_RESOURCE = "/tax-rates.csv";
    private static final String POWER_TABLE = "de potencia";
    private static final String TAX_TABLE = "fiscal";

    private final RatesHolder<PowerRate> powerRates = new RatesHolder<>();
    private final RatesHolder<TaxRate> taxRates = new RatesHolder<>();

    @Override
    public PowerRate powerRateFor(LocalDate date) throws IOException {
        return load(powerRates, POWER_RATES_RESOURCE, 4, OfficialRatesProvider::parsePowerRate, POWER_TABLE).stream()
                .filter(rate -> rate.appliesOn(date))
                .findFirst()
                .orElseThrow(() -> new IOException("No hay tarifa oficial de potencia configurada para " + date + ". No se extrapola una tarifa de otro periodo."));
    }

    @Override
    public TaxRate taxRateFor(LocalDate issueDate) throws IOException {
        return load(taxRates, TAX_RATES_RESOURCE, 5, OfficialRatesProvider::parseTaxRate, TAX_TABLE).stream()
                .filter(rate -> rate.appliesOn(issueDate))
                .findFirst()
                .orElseThrow(() -> new IOException("No hay tipos fiscales configurados para la fecha de emisión " + issueDate + "."));
    }

    private static <T extends VersionedRate> List<T> load(RatesHolder<T> holder, String resource, int columns,
                                                          Function<String[], T> parser, String tableName) throws IOException {
        List<T> loaded = holder.value;
        if (loaded == null) {
            synchronized (holder) {
                loaded = holder.value;
                if (loaded == null) {
                    loaded = loadRates(resource, columns, parser, tableName);
                    holder.value = loaded;
                }
            }
        }
        return loaded;
    }

    private static <T extends VersionedRate> List<T> loadRates(String resource, int columns,
                                                               Function<String[], T> parser, String tableName)
            throws IOException {
        List<T> rates = new ArrayList<>();
        for (String[] row : readCsv(resource, columns)) {
            rates.add(parser.apply(row));
        }
        rates.sort(Comparator.comparing(VersionedRate::validFrom));
        validateNonOverlapping(rates, tableName);
        return List.copyOf(rates);
    }

    private static PowerRate parsePowerRate(String[] row) {
        return new PowerRate(LocalDate.parse(row[0]), LocalDate.parse(row[1]),
                new BigDecimal(row[2]), new BigDecimal(row[3]));
    }

    private static TaxRate parseTaxRate(String[] row) {
        return new TaxRate(LocalDate.parse(row[0]), LocalDate.parse(row[1]),
                new BigDecimal(row[2]), new BigDecimal(row[3]), new BigDecimal(row[4]));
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

    private static <T extends VersionedRate> void validateNonOverlapping(List<T> rates, String tableName) throws IOException {
        for (int i = 1; i < rates.size(); i++) {
            if (!rates.get(i - 1).validTo().isBefore(rates.get(i).validFrom())) {
                throw new IOException("La tabla " + tableName + " contiene vigencias solapadas.");
            }
        }
    }

    private static final class RatesHolder<T> {
        private volatile List<T> value;
    }
}
