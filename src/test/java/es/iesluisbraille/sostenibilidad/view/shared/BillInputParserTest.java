package es.iesluisbraille.sostenibilidad.view.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BillInputParserTest {
    @Test
    void readsDecimalCommaAndRejectsOutOfRangePower() {
        assertEquals(new BigDecimal("4.6"), BillInputParser.readPower(" 4,6 ", "P1"));
        assertEquals("La potencia P2 no puede superar 10 kW en PVPC 2.0TD.",
                assertThrows(IllegalArgumentException.class, () -> BillInputParser.readPower("10.1", "P2")).getMessage());
        assertEquals("El dato de alquiler diario antes de impuestos debe ser un número no negativo.",
                assertThrows(IllegalArgumentException.class,
                        () -> BillInputParser.readNonNegativeDecimal("-1", "alquiler diario antes de impuestos")).getMessage());
    }

    @Test
    void interpretsYesNoAnswers() {
        assertTrue(BillInputParser.readYesNo(" Sí "));
        assertTrue(BillInputParser.readYesNo("SI"));
        assertFalse(BillInputParser.readYesNo("no"));
        assertThrows(IllegalArgumentException.class, () -> BillInputParser.readYesNo("quizá"));
    }

    @Test
    void readsIssueDateInIsoFormat() {
        assertEquals(LocalDate.of(2026, 11, 5), BillInputParser.readIssueDate(" 2026-11-05 "));
        assertThrows(IllegalArgumentException.class, () -> BillInputParser.readIssueDate("05/11/2026"));
    }
}
