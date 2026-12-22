package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;

import java.io.IOException;
import java.nio.file.Path;

/** Escritura del CSV de detalle horario sin sobrescribir informes anteriores. */
public interface HourlyDetailWriter {
    Path writeNextToInput(Path inputCsv, BillBreakdown breakdown) throws IOException;
}
