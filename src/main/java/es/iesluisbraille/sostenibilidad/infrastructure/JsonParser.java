package es.iesluisbraille.sostenibilidad.infrastructure;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pequeño parser JSON para no requerir dependencias externas en la aplicación. */
final class JsonParser {
    private final String input;
    private int position;

    private JsonParser(String input) {
        this.input = input;
    }

    static Object parse(String input) {
        JsonParser parser = new JsonParser(input);
        Object result = parser.parseValue();
        parser.skipWhitespace();
        if (parser.position != input.length()) {
            throw parser.error("Hay contenido después del documento JSON.");
        }
        return result;
    }

    private Object parseValue() {
        skipWhitespace();
        if (position >= input.length()) {
            throw error("El documento JSON está vacío o incompleto.");
        }
        return switch (input.charAt(position)) {
            case '{' -> parseObject();
            case '[' -> parseArray();
            case '"' -> parseString();
            case 't' -> parseLiteral("true", Boolean.TRUE);
            case 'f' -> parseLiteral("false", Boolean.FALSE);
            case 'n' -> parseLiteral("null", null);
            default -> parseNumber();
        };
    }

    private Map<String, Object> parseObject() {
        position++;
        Map<String, Object> values = new LinkedHashMap<>();
        skipWhitespace();
        if (consume('}')) {
            return values;
        }
        while (true) {
            skipWhitespace();
            if (position >= input.length() || input.charAt(position) != '"') {
                throw error("Se esperaba una clave JSON entre comillas.");
            }
            String key = parseString();
            skipWhitespace();
            expect(':');
            values.put(key, parseValue());
            skipWhitespace();
            if (consume('}')) {
                return values;
            }
            expect(',');
        }
    }

    private List<Object> parseArray() {
        position++;
        List<Object> values = new ArrayList<>();
        skipWhitespace();
        if (consume(']')) {
            return values;
        }
        while (true) {
            values.add(parseValue());
            skipWhitespace();
            if (consume(']')) {
                return values;
            }
            expect(',');
        }
    }

    private String parseString() {
        expect('"');
        StringBuilder value = new StringBuilder();
        while (position < input.length()) {
            char current = input.charAt(position++);
            if (current == '"') {
                return value.toString();
            }
            if (current == '\\') {
                if (position >= input.length()) {
                    throw error("Escape JSON incompleto.");
                }
                char escaped = input.charAt(position++);
                switch (escaped) {
                    case '"', '\\', '/' -> value.append(escaped);
                    case 'b' -> value.append('\b');
                    case 'f' -> value.append('\f');
                    case 'n' -> value.append('\n');
                    case 'r' -> value.append('\r');
                    case 't' -> value.append('\t');
                    case 'u' -> value.append(parseUnicodeEscape());
                    default -> throw error("Escape JSON inválido.");
                }
            } else {
                if (current < 0x20) {
                    throw error("Carácter de control no permitido en cadena JSON.");
                }
                value.append(current);
            }
        }
        throw error("Cadena JSON sin cerrar.");
    }

    private char parseUnicodeEscape() {
        if (position + 4 > input.length()) {
            throw error("Escape Unicode incompleto.");
        }
        try {
            char value = (char) Integer.parseInt(input.substring(position, position + 4), 16);
            position += 4;
            return value;
        } catch (NumberFormatException exception) {
            throw error("Escape Unicode inválido.");
        }
    }

    private Object parseNumber() {
        int start = position;
        if (consume('-') && position >= input.length()) {
            throw error("Número JSON incompleto.");
        }
        if (consume('0')) {
            if (position < input.length() && Character.isDigit(input.charAt(position))) {
                throw error("Número JSON con cero inicial.");
            }
        } else {
            consumeDigits(true);
        }
        if (consume('.')) {
            consumeDigits(true);
        }
        if (consume('e') || consume('E')) {
            if (!consume('+')) {
                consume('-');
            }
            consumeDigits(true);
        }
        try {
            return new BigDecimal(input.substring(start, position));
        } catch (NumberFormatException exception) {
            throw error("Número JSON inválido.");
        }
    }

    private void consumeDigits(boolean required) {
        int start = position;
        while (position < input.length() && Character.isDigit(input.charAt(position))) {
            position++;
        }
        if (required && start == position) {
            throw error("Se esperaba un dígito.");
        }
    }

    private Object parseLiteral(String literal, Object result) {
        if (!input.startsWith(literal, position)) {
            throw error("Valor JSON inválido.");
        }
        position += literal.length();
        return result;
    }

    private void skipWhitespace() {
        while (position < input.length() && Character.isWhitespace(input.charAt(position))) {
            position++;
        }
    }

    private void expect(char expected) {
        if (!consume(expected)) {
            throw error("Se esperaba '" + expected + "'.");
        }
    }

    private boolean consume(char expected) {
        if (position < input.length() && input.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " Posición " + position + ".");
    }
}
