package es.iesluisbraille.sostenibilidad;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MonthConsumptionValidator {
    public static final ZoneId ZONE = ZoneId.of("Europe/Madrid");

    public void validate(YearMonth month, List<ConsumptionEntry> entries) {
        if (month == null || entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("El mes y los consumos son obligatorios.");
        }

        Instant monthStart = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant monthEnd = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
        Map<Instant, ConsumptionEntry> byTimestamp = new HashMap<>();
        for (ConsumptionEntry entry : entries) {
            Instant timestamp = entry.timestamp();
            if (timestamp.isBefore(monthStart) || !timestamp.isBefore(monthEnd)) {
                throw new IllegalArgumentException("El intervalo " + timestamp + " no pertenece al mes " + month + ".");
            }
            if (timestamp.getEpochSecond() % 3600 != 0 || timestamp.getNano() != 0) {
                throw new IllegalArgumentException("El intervalo " + timestamp + " no comienza en una hora exacta.");
            }
            if (byTimestamp.putIfAbsent(timestamp, entry) != null) {
                throw new IllegalArgumentException("El CSV contiene un intervalo duplicado: " + timestamp + ".");
            }
        }

        for (Instant expected = monthStart; expected.isBefore(monthEnd); expected = expected.plusSeconds(3600)) {
            if (!byTimestamp.containsKey(expected)) {
                throw new IllegalArgumentException("Falta el consumo del intervalo " + expected + ".");
            }
        }
        if (byTimestamp.size() != entries.size()) {
            throw new IllegalArgumentException("El CSV contiene intervalos duplicados.");
        }
    }
}
