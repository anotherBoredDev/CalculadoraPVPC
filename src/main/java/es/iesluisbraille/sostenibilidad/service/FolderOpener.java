package es.iesluisbraille.sostenibilidad.service;

import java.io.IOException;
import java.nio.file.Path;

/** Apertura de la carpeta del CSV de detalle en el sistema operativo. */
public interface FolderOpener {
    /** Abre la carpeta y devuelve true; devuelve false si el sistema no lo permite. */
    boolean open(Path folder) throws IOException;
}
