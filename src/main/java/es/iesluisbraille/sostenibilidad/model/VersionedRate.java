package es.iesluisbraille.sostenibilidad.model;

import java.time.LocalDate;

/** Tipo o tarifa vigente en un rango cerrado de fechas. */
public interface VersionedRate {
    LocalDate validFrom();

    LocalDate validTo();

    default boolean appliesOn(LocalDate date) {
        return !date.isBefore(validFrom()) && !date.isAfter(validTo());
    }
}
