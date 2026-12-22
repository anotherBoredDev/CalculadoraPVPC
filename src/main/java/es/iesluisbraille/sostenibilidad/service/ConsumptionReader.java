package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Lectura de consumos horarios desde un fichero de entrada. */
public interface ConsumptionReader {
    List<ConsumptionEntry> read(Path path) throws IOException;
}
