package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.service.ConsumptionReader;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CsvConsumptionReader implements ConsumptionReader {
    @Override
    public List<ConsumptionEntry> read(Path path) throws IOException {
        if (path == null || !Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new IOException("No se puede leer el fichero CSV indicado: " + path);
        }

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            throw new IOException("El fichero CSV está vacío.");
        }

        String headerLine = lines.getFirst().replace("\uFEFF", "");
        char delimiter = headerLine.contains(";") ? ';' : ',';
        List<String> headers = splitCsvLine(headerLine, delimiter);
        if (headers.size() != 2) {
            throw new IOException("La cabecera debe tener dos columnas: datetime,consumption_kwh.");
        }

        int timestampColumn = -1;
        int consumptionColumn = -1;
        for (int i = 0; i < headers.size(); i++) {
            String header = headers.get(i).trim().toLowerCase(Locale.ROOT);
            if (header.equals("datetime") || header.equals("fecha_hora")) {
                timestampColumn = i;
            } else if (header.equals("consumption_kwh") || header.equals("consumo_kwh")) {
                consumptionColumn = i;
            }
        }
        if (timestampColumn < 0 || consumptionColumn < 0 || timestampColumn == consumptionColumn) {
            throw new IOException("Columnas no reconocidas. Usa datetime,consumption_kwh (o fecha_hora,consumo_kwh).");
        }

        List<ConsumptionEntry> entries = new ArrayList<>();
        for (int lineNumber = 2; lineNumber <= lines.size(); lineNumber++) {
            String line = lines.get(lineNumber - 1).trim();
            if (line.isEmpty()) {
                continue;
            }
            try {
                List<String> fields = splitCsvLine(line, delimiter);
                if (fields.size() != 2) {
                    throw new IllegalArgumentException("se esperaban dos columnas");
                }
                String timestampText = fields.get(timestampColumn).trim();
                String consumptionText = fields.get(consumptionColumn).trim();
                if (delimiter == ';' && consumptionText.contains(",") && !consumptionText.contains(".")) {
                    consumptionText = consumptionText.replace(',', '.');
                }
                OffsetDateTime offsetTimestamp = OffsetDateTime.parse(timestampText);
                if (!offsetTimestamp.getOffset().equals(offsetTimestamp.toInstant().atZone(BillingPeriod.ZONE).getOffset())) {
                    throw new IllegalArgumentException("el offset no corresponde a la hora peninsular Europe/Madrid");
                }
                var timestamp = offsetTimestamp.toInstant();
                BigDecimal consumption = new BigDecimal(consumptionText);
                entries.add(new ConsumptionEntry(timestamp, consumption));
            } catch (DateTimeParseException | IllegalArgumentException exception) {
                throw new IOException("Error en la fila " + lineNumber + ": " + exception.getMessage(), exception);
            }
        }
        if (entries.isEmpty()) {
            throw new IOException("El CSV no contiene registros de consumo.");
        }
        return List.copyOf(entries);
    }

    private static List<String> splitCsvLine(String line, char delimiter) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == delimiter && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(current);
            }
        }
        if (quoted) {
            throw new IOException("Campo CSV entrecomillado sin cerrar.");
        }
        fields.add(field.toString());
        return fields;
    }
}
