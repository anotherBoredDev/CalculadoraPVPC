package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import es.iesluisbraille.sostenibilidad.service.BillingPeriodValidator;

import java.time.Instant;
import java.util.List;

public final class CsvBillingPeriodValidator implements BillingPeriodValidator {
    @Override
    public BillingPeriod validate(List<ConsumptionEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("El CSV debe contener al menos un intervalo horario.");
        }

        Instant previous = null;
        for (int i = 0; i < entries.size(); i++) {
            Instant current = entries.get(i).timestamp();
            if (current.getEpochSecond() % BillingPeriod.INTERVAL_SECONDS != 0 || current.getNano() != 0) {
                throw new IllegalArgumentException("El intervalo de la fila " + (i + 2) + " no comienza en una hora exacta.");
            }
            // CSV reader checks the supplied wall-clock offset before reducing timestamps to Instants.
            if (previous != null) {
                if (!current.isAfter(previous)) {
                    throw new IllegalArgumentException("El CSV debe estar ordenado cronológicamente y no contener intervalos duplicados (fila " + (i + 2) + ").");
                }
                if (!current.equals(previous.plusSeconds(BillingPeriod.INTERVAL_SECONDS))) {
                    throw new IllegalArgumentException("Falta o sobra un intervalo entre " + previous + " y " + current + ".");
                }
            }
            previous = current;
        }

        Instant start = entries.getFirst().timestamp();
        Instant endExclusive = entries.getLast().timestamp().plusSeconds(BillingPeriod.INTERVAL_SECONDS);
        return new BillingPeriod(start, endExclusive);
    }
}
