package es.iesluisbraille.sostenibilidad.service;

import java.io.IOException;

/** Resolución del token de acceso a ESIOS sin exponerlo en la interfaz de usuario. */
public interface TokenProvider {
    String loadToken() throws IOException;
}
