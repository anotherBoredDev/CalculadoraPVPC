package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record BillBreakdown(
        BillingPeriod period,
        LocalDate issueDate,
        long billingDays,
        BigDecimal totalConsumptionKwh,
        BigDecimal energyEuro,
        BigDecimal powerP1Euro,
        BigDecimal powerP2Euro,
        BigDecimal meterRentalEuro,
        BigDecimal ieeEuro,
        BigDecimal ieeRate,
        BigDecimal vatEuro,
        BigDecimal vatRate,
        BigDecimal totalEuro,
        List<HourlyLine> hourlyLines) {

    public BillBreakdown {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(issueDate, "issueDate");
        if (billingDays <= 0) {
            throw new IllegalArgumentException("El desglose debe abarcar al menos un día.");
        }
        Objects.requireNonNull(totalConsumptionKwh, "totalConsumptionKwh");
        Objects.requireNonNull(energyEuro, "energyEuro");
        Objects.requireNonNull(powerP1Euro, "powerP1Euro");
        Objects.requireNonNull(powerP2Euro, "powerP2Euro");
        Objects.requireNonNull(meterRentalEuro, "meterRentalEuro");
        Objects.requireNonNull(ieeEuro, "ieeEuro");
        Objects.requireNonNull(ieeRate, "ieeRate");
        Objects.requireNonNull(vatEuro, "vatEuro");
        Objects.requireNonNull(vatRate, "vatRate");
        Objects.requireNonNull(totalEuro, "totalEuro");
        hourlyLines = List.copyOf(Objects.requireNonNull(hourlyLines, "hourlyLines"));
    }

    public record HourlyLine(Instant timestamp, BigDecimal consumptionKwh,
                             BigDecimal priceEuroPerKwh, BigDecimal energyCostEuro) {
        public HourlyLine {
            Objects.requireNonNull(timestamp, "timestamp");
            Objects.requireNonNull(consumptionKwh, "consumptionKwh");
            Objects.requireNonNull(priceEuroPerKwh, "priceEuroPerKwh");
            Objects.requireNonNull(energyCostEuro, "energyCostEuro");
        }
    }
}
