package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.PowerRate;
import es.iesluisbraille.sostenibilidad.model.TaxRate;

import java.io.IOException;
import java.time.LocalDate;

/** Consulta de tarifas de potencia y tipos fiscales vigentes por fecha. */
public interface RatesProvider {
    PowerRate powerRateFor(LocalDate date) throws IOException;

    TaxRate taxRateFor(LocalDate issueDate) throws IOException;
}
