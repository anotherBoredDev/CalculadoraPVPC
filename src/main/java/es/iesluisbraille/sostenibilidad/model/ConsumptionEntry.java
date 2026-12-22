package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.time.Instant;

public record ConsumptionEntry(Instant timestamp, BigDecimal kilowattHours) {
    public ConsumptionEntry {
        if (timestamp == null) {
            throw new IllegalArgumentException("La fecha/hora del consumo es obligatoria.");
        }
        if (kilowattHours == null || kilowattHours.signum() < 0) {
            throw new IllegalArgumentException("El consumo debe ser un número no negativo.");
        }
    }
}
