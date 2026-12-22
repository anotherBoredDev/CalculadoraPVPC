package es.iesluisbraille.sostenibilidad.view.shared;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.PricingMode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BillSummaryFormatterTest {
    @Test
    void warnsOnlyInFictionalDemoModeAndShowsRentalCondition() {
        Instant timestamp = Instant.parse("2026-10-02T00:00:00Z");
        BillingPeriod period = new BillingPeriod(timestamp, timestamp.plusSeconds(3600));
        var line = new BillBreakdown.HourlyLine(timestamp, BigDecimal.ONE,
                new BigDecimal("0.2"), new BigDecimal("0.2"));
        BillBreakdown bill = new BillBreakdown(period, LocalDate.of(2026, 11, 5), 1,
                BigDecimal.ONE, new BigDecimal("0.20"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("0.01"), new BigDecimal("0.0511269632"),
                new BigDecimal("0.04"), new BigDecimal("0.21"), new BigDecimal("0.25"), List.of(line));

        String demo = BillSummaryFormatter.format(bill, BigDecimal.ZERO, BigDecimal.ZERO,
                false, Path.of("consumo-detalle.csv"), PricingMode.DEMO_FICTICIO);
        String real = BillSummaryFormatter.format(bill, BigDecimal.ZERO, BigDecimal.ZERO,
                true, Path.of("consumo-detalle.csv"), PricingMode.REAL_ESIOS);

        assertTrue(demo.contains("ATENCIÓN: el precio PVPC del modo demo es ficticio"));
        assertFalse(real.contains("ATENCIÓN: el precio PVPC del modo demo es ficticio"));
        assertTrue(demo.contains("Alquiler del contador: 0,00 € (contador no alquilado)"));
        assertTrue(real.contains("Alquiler del contador (antes de impuestos): 0.00 €"));
        assertTrue(demo.contains("Detalle horario: consumo-detalle.csv"));
        assertTrue(demo.contains("Impuesto eléctrico (5.11269632%): 0.01 €"));
    }
}
