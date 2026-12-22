package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Tarifa oficial de potencia P1/P2 (€/kW·año) aplicable en un rango de fechas. */
public record PowerRate(LocalDate validFrom, LocalDate validTo,
                        BigDecimal p1EuroPerKwYear, BigDecimal p2EuroPerKwYear) implements VersionedRate {
    public PowerRate {
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        Objects.requireNonNull(p1EuroPerKwYear, "p1EuroPerKwYear");
        Objects.requireNonNull(p2EuroPerKwYear, "p2EuroPerKwYear");
        if (validTo.isBefore(validFrom) || p1EuroPerKwYear.signum() < 0 || p2EuroPerKwYear.signum() < 0) {
            throw new IllegalArgumentException("La tabla de potencia contiene un intervalo o importe no válido.");
        }
    }
}
