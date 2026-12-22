package es.iesluisbraille.sostenibilidad.infrastructure;

import es.iesluisbraille.sostenibilidad.service.TokenProvider;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class EsiosTokenProvider implements TokenProvider {
    @Override
    public String loadToken() throws IOException {
        String environmentToken = System.getenv("ESIOS_TOKEN");
        if (environmentToken != null && !environmentToken.isBlank()) {
            return environmentToken.trim();
        }
        return loadFromEnvFile(Path.of(".env"));
    }

    static String loadFromEnvFile(Path envFile) throws IOException {
        return loadFromEnvFile(envFile, System.getenv());
    }

    static String loadFromEnvFile(Path envFile, Map<String, String> environment) throws IOException {
        String environmentToken = environment.get("ESIOS_TOKEN");
        if (environmentToken != null && !environmentToken.isBlank()) {
            return environmentToken.trim();
        }
        if (!Files.isRegularFile(envFile)) {
            throw new IOException("No se encontró .env. Crea ese fichero en la carpeta desde la que ejecutas el programa con la línea ESIOS_TOKEN=tu_token.");
        }
        for (String line : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (trimmed.startsWith("export ")) {
                trimmed = trimmed.substring("export ".length()).trim();
            }
            int separator = trimmed.indexOf('=');
            if (separator <= 0 || !trimmed.substring(0, separator).trim().equals("ESIOS_TOKEN")) {
                continue;
            }
            String value = trimmed.substring(separator + 1).trim();
            if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                    || (value.startsWith("'") && value.endsWith("'")))) {
                value = value.substring(1, value.length() - 1);
            }
            if (!value.isBlank() && !value.equals("tu_token_aqui")) {
                return value;
            }
        }
        throw new IOException("No se encontró un valor válido para ESIOS_TOKEN en .env ni en las variables de entorno.");
    }
}
