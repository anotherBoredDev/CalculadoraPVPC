package es.iesluisbraille.sostenibilidad.infrastructure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EsiosTokenProviderTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsTokenFromDotEnvWithoutExposingIt() throws IOException {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, "# token local\nESIOS_TOKEN=\"demo-secret-value\"\n");
        assertEquals("demo-secret-value", EsiosTokenProvider.loadFromEnvFile(envFile, Map.of()));
    }

    @Test
    void environmentVariableOverridesDotEnv() throws IOException {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, "ESIOS_TOKEN=file-value\n");
        assertEquals("environment-value", EsiosTokenProvider.loadFromEnvFile(envFile, Map.of("ESIOS_TOKEN", "environment-value")));
    }

    @Test
    void rejectsExamplePlaceholder() throws IOException {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, "ESIOS_TOKEN=tu_token_aqui\n");
        assertThrows(IOException.class, () -> EsiosTokenProvider.loadFromEnvFile(envFile, Map.of()));
    }
}
