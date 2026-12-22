package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BillBreakdown(
        BillingPeriod period,
        LocalDate invoiceDate,
        long billingDays,
        BigDecimal totalConsumptionKwh,
        BigDecimal energyEuro,
        BigDecimal powerP1Euro,
        BigDecimal powerP2Euro,
        BigDecimal meterRentalEuro,
        BigDecimal electricityTaxEuro,
        BigDecimal electricityTaxRate,
        BigDecimal vatEuro,
        BigDecimal vatRate,
        BigDecimal totalEuro,
        List<HourlyLine> hourlyLines) {

    public record HourlyLine(Instant timestamp, BigDecimal consumptionKwh,
                             BigDecimal priceEuroPerKwh, BigDecimal energyCostEuro) {
    }
}
