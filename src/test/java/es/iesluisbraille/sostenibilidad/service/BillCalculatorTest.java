package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BillCalculatorTest {
    private final BillCalculator calculator = new BillCalculator(new OfficialRatesProvider());

    BillCalculatorTest() throws java.io.IOException {
    }

    @Test
    void calculatesEnergyPowerTaxesAndMeterRentSeparately() throws java.io.IOException {
        Instant start = Instant.parse("2026-05-31T10:00:00Z");
        BillingPeriod period = new BillingPeriod(start, start.plusSeconds(3600));
        BillBreakdown bill = calculator.calculate(period,
                List.of(new ConsumptionEntry(start, new BigDecimal("100"))),
                Map.of(start, BigDecimal.ONE),
                BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDate.of(2026, 6, 1), new BigDecimal("1.00"));

        assertEquals(new BigDecimal("100.00"), bill.energyEuro());
        assertEquals(new BigDecimal("1.00"), bill.meterRentalEuro());
        assertEquals(new BigDecimal("5.11"), bill.electricityTaxEuro());
        assertEquals(new BigDecimal("22.28"), bill.vatEuro());
        assertEquals(new BigDecimal("128.39"), bill.totalEuro());
    }

    @Test
    void appliesLeapYearPowerProrationForAOneDayPeriod() throws java.io.IOException {
        Instant start = Instant.parse("2026-02-01T00:00:00Z");
        BillingPeriod period = new BillingPeriod(start, start.plusSeconds(3600));
        BillBreakdown bill = calculator.calculate(period,
                List.of(new ConsumptionEntry(start, BigDecimal.ZERO)),
                Map.of(start, BigDecimal.ZERO),
                new BigDecimal("4.6"), new BigDecimal("4.6"),
                LocalDate.of(2026, 2, 1), null);

        assertEquals(1, bill.billingDays());
        assertEquals(new BigDecimal("0.39"), bill.powerP1Euro());
        assertEquals(new BigDecimal("0.01"), bill.powerP2Euro());
    }
}
