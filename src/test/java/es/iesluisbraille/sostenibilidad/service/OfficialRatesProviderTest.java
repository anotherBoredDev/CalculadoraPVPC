package es.iesluisbraille.sostenibilidad.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OfficialRatesProviderTest {
    private final OfficialRatesProvider rates = new OfficialRatesProvider();

    OfficialRatesProviderTest() throws IOException {
    }

    @Test
    void providesVersionedPowerTermsFor2025And2026() throws IOException {
        var rate2025 = rates.powerRateFor(LocalDate.of(2025, 6, 1));
        var rate2026 = rates.powerRateFor(LocalDate.of(2026, 6, 1));

        assertEquals("30.043550", rate2025.p1EuroPerKwYear().toPlainString());
        assertEquals("0.697588", rate2025.p2EuroPerKwYear().toPlainString());
        assertEquals("30.817413", rate2026.p1EuroPerKwYear().toPlainString());
        assertEquals("0.725423", rate2026.p2EuroPerKwYear().toPlainString());
    }

    @Test
    void usesInvoiceDateForTaxRatesAndRejectsUnsupportedYears() throws IOException {
        var reduced = rates.taxRateFor(LocalDate.of(2026, 4, 15));
        var standard = rates.taxRateFor(LocalDate.of(2026, 6, 1));

        assertEquals("0.005", reduced.ieeRate().toPlainString());
        assertEquals("0.10", reduced.vatRate().toPlainString());
        assertEquals("0.0511269632", standard.ieeRate().toPlainString());
        assertEquals("0.21", standard.vatRate().toPlainString());
        assertThrows(IOException.class, () -> rates.powerRateFor(LocalDate.of(2024, 12, 31)));
    }
}
