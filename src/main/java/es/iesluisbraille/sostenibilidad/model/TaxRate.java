package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Tipos del IEE y del IVA, y mínimo legal del IEE, aplicables en un rango de fechas. */
public record TaxRate(LocalDate validFrom, LocalDate validTo,
                      BigDecimal ieeRate, BigDecimal vatRate, BigDecimal ieeMinimumEuroPerMwh) implements VersionedRate {
    public TaxRate {
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        Objects.requireNonNull(ieeRate, "ieeRate");
        Objects.requireNonNull(vatRate, "vatRate");
        Objects.requireNonNull(ieeMinimumEuroPerMwh, "ieeMinimumEuroPerMwh");
        if (validTo.isBefore(validFrom) || ieeRate.signum() < 0 || vatRate.signum() < 0
                || ieeMinimumEuroPerMwh.signum() < 0) {
            throw new IllegalArgumentException("La tabla fiscal contiene un intervalo o importe no válido.");
        }
    }
}
