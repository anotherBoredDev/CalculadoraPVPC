package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Último precio PVPC horario ya publicado para la península. */
public record LatestPublishedPrice(Instant timestamp, BigDecimal euroPerKwh) {
    public LatestPublishedPrice {
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(euroPerKwh, "euroPerKwh");
    }
}
