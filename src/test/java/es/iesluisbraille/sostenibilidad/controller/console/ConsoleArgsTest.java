package es.iesluisbraille.sostenibilidad.controller.console;

import es.iesluisbraille.sostenibilidad.model.PricingMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleArgsTest {
    @Test
    void acceptsDocumentedFlagCombinations() {
        assertEquals(new ConsoleArgs(false, PricingMode.REAL_ESIOS), ConsoleArgs.parse(new String[]{"--consola"}));
        assertEquals(new ConsoleArgs(false, PricingMode.DEMO_FICTICIO), ConsoleArgs.parse(new String[]{"--consola", "--demo"}));
        assertEquals(new ConsoleArgs(true, PricingMode.REAL_ESIOS), ConsoleArgs.parse(new String[]{"--consola", "--actual"}));
        assertEquals(new ConsoleArgs(false, PricingMode.DEMO_FICTICIO), ConsoleArgs.parse(new String[]{"--demo"}));
        assertEquals(new ConsoleArgs(true, PricingMode.REAL_ESIOS), ConsoleArgs.parse(new String[]{"--actual"}));
        assertEquals(new ConsoleArgs(false, PricingMode.DEMO_FICTICIO), ConsoleArgs.parse(new String[]{"--CONSOLA", "--Demo"}));
    }

    @Test
    void rejectsUnknownDuplicatedOrConflictingFlags() {
        assertNull(ConsoleArgs.parse(null));
        assertNull(ConsoleArgs.parse(new String[0]));
        assertNull(ConsoleArgs.parse(new String[]{"--demo", "--actual"}));
        assertNull(ConsoleArgs.parse(new String[]{"--consola", "--demo", "--actual"}));
        assertNull(ConsoleArgs.parse(new String[]{"--demo", "--demo"}));
        assertNull(ConsoleArgs.parse(new String[]{"--desconocido"}));
        assertFalse(ConsoleArgs.parse(new String[]{"--consola"}).latestPriceMode());
        assertTrue(ConsoleArgs.parse(new String[]{"--actual"}).latestPriceMode());
    }
}
