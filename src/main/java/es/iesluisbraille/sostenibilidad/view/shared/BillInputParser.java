package es.iesluisbraille.sostenibilidad.view.shared;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Parseo y validación de los datos de entrada comunes a la consola y la GUI. */
public final class BillInputParser {
    private static final BigDecimal MAX_PVPC_POWER_KW = BigDecimal.TEN;

    private BillInputParser() {
    }

    public static BigDecimal readPower(String text, String period) {
        BigDecimal value = readNonNegativeDecimal(text, "potencia " + period);
        if (value.compareTo(MAX_PVPC_POWER_KW) > 0) {
            throw new IllegalArgumentException("La potencia " + period + " no puede superar 10 kW en PVPC 2.0TD.");
        }
        return value;
    }

    public static BigDecimal readNonNegativeDecimal(String text, String label) {
        try {
            BigDecimal value = new BigDecimal(text.trim().replace(',', '.'));
            if (value.signum() < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("El dato de " + label + " debe ser un número no negativo.");
        }
    }

    public static boolean readYesNo(String text) {
        String answer = text.trim().toLowerCase(Locale.ROOT);
        if (answer.equals("s") || answer.equals("si") || answer.equals("sí")) {
            return true;
        }
        if (answer.equals("n") || answer.equals("no")) {
            return false;
        }
        throw new IllegalArgumentException("Responde sí o no para indicar si el contador está alquilado.");
    }

    public static LocalDate readIssueDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("La fecha de emisión debe tener el formato AAAA-MM-DD, por ejemplo 2026-11-05.");
        }
    }
}
