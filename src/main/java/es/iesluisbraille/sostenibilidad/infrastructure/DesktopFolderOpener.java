package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.service.FolderOpener;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;

/** Abre carpetas con la integración de escritorio del sistema operativo. */
public final class DesktopFolderOpener implements FolderOpener {
    @Override
    public boolean open(Path folder) throws IOException {
        if (!Desktop.isDesktopSupported()) {
            return false;
        }
        Desktop.getDesktop().open(folder.toFile());
        return true;
    }
}
