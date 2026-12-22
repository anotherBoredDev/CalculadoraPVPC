package es.iesluisbraille.sostenibilidad.infrastructure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvConsumptionReaderTest {
    @TempDir
    Path tempDir;

    @Test
    void readsCommaSeparatedCsvAndOffsetTimestamps() throws IOException {
        Path csv = tempDir.resolve("consumo.csv");
        Files.writeString(csv, "datetime,consumption_kwh\n2026-10-02T01:00:00+02:00,2.0\n");

        List<es.iesluisbraille.sostenibilidad.model.ConsumptionEntry> result = new CsvConsumptionReader().read(csv);

        assertEquals(1, result.size());
        assertEquals("2.0", result.getFirst().kilowattHours().toPlainString());
        assertEquals("2026-10-01T23:00:00Z", result.getFirst().timestamp().toString());
    }

    @Test
    void readsSpanishSemicolonCsvAndDecimalComma() throws IOException {
        Path csv = tempDir.resolve("consumo-es.csv");
        Files.writeString(csv, "fecha_hora;consumo_kwh\n2026-10-02T01:00:00+02:00;0,35\n");

        List<es.iesluisbraille.sostenibilidad.model.ConsumptionEntry> result = new CsvConsumptionReader().read(csv);

        assertEquals("0.35", result.getFirst().kilowattHours().toPlainString());
    }

    @Test
    void rejectsTimestampWithoutOffset() throws IOException {
        Path csv = tempDir.resolve("sin-zona.csv");
        Files.writeString(csv, "datetime,consumption_kwh\n2026-10-02T01:00:00,1\n");

        assertThrows(IOException.class, () -> new CsvConsumptionReader().read(csv));
    }

    @Test
    void rejectsOffsetThatDoesNotMatchPeninsularTime() throws IOException {
        Path csv = tempDir.resolve("offset-incorrecto.csv");
        Files.writeString(csv, "datetime,consumption_kwh\n2026-10-02T01:00:00+01:00,1\n");

        assertThrows(IOException.class, () -> new CsvConsumptionReader().read(csv));
    }
}
