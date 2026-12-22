package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BillCalculator {
    private static final BigDecimal MAX_PVPC_POWER_KW = BigDecimal.TEN;
    private static final BigDecimal ONE_THOUSAND = BigDecimal.valueOf(1000);

    private final OfficialRatesProvider ratesProvider;

    public BillCalculator(OfficialRatesProvider ratesProvider) {
        this.ratesProvider = ratesProvider;
    }

    public BillBreakdown calculate(BillingPeriod period,
                                   List<ConsumptionEntry> consumptions,
                                   Map<java.time.Instant, BigDecimal> pricesEuroPerKwh,
                                   BigDecimal powerP1Kw,
                                   BigDecimal powerP2Kw,
                                   LocalDate invoiceDate,
                                   BigDecimal meterRentalEuroPerDay) throws IOException {
        validatePower(powerP1Kw, "P1");
        validatePower(powerP2Kw, "P2");
        if (invoiceDate == null) {
            throw new IllegalArgumentException("La fecha de emisión de la factura es obligatoria.");
        }
        if (meterRentalEuroPerDay != null && meterRentalEuroPerDay.signum() < 0) {
            throw new IllegalArgumentException("El alquiler diario del contador debe ser no negativo.");
        }

        BigDecimal totalKwh = BigDecimal.ZERO;
        BigDecimal rawEnergyCost = BigDecimal.ZERO;
        List<BillBreakdown.HourlyLine> hourlyLines = new ArrayList<>();
        for (ConsumptionEntry consumption : consumptions) {
            BigDecimal price = pricesEuroPerKwh.get(consumption.timestamp());
            if (price == null) {
                throw new IllegalArgumentException("No hay precio PVPC para el intervalo " + consumption.timestamp() + ".");
            }
            BigDecimal cost = consumption.kilowattHours().multiply(price);
            totalKwh = totalKwh.add(consumption.kilowattHours());
            rawEnergyCost = rawEnergyCost.add(cost);
            hourlyLines.add(new BillBreakdown.HourlyLine(consumption.timestamp(), consumption.kilowattHours(), price, cost));
        }

        BigDecimal energy = money(rawEnergyCost);
        BigDecimal powerP1 = BigDecimal.ZERO;
        BigDecimal powerP2 = BigDecimal.ZERO;
        LocalDate billingDay = period.localStartDate();
        long days = period.billingDays();
        for (long day = 0; day < days; day++) {
            LocalDate applicableDate = billingDay.plusDays(day);
            OfficialRatesProvider.PowerRate rate = ratesProvider.powerRateFor(applicableDate);
            BigDecimal divisor = BigDecimal.valueOf(applicableDate.lengthOfYear());
            powerP1 = powerP1.add(powerP1Kw.multiply(rate.p1EuroPerKwYear()).divide(divisor, 12, RoundingMode.HALF_UP));
            powerP2 = powerP2.add(powerP2Kw.multiply(rate.p2EuroPerKwYear()).divide(divisor, 12, RoundingMode.HALF_UP));
        }
        powerP1 = money(powerP1);
        powerP2 = money(powerP2);

        BigDecimal rental = meterRentalEuroPerDay == null
                ? BigDecimal.ZERO
                : money(meterRentalEuroPerDay.multiply(BigDecimal.valueOf(days)));

        OfficialRatesProvider.TaxRate taxRate = ratesProvider.taxRateFor(invoiceDate);
        BigDecimal ieeBase = energy.add(powerP1).add(powerP2);
        BigDecimal calculatedIee = ieeBase.multiply(taxRate.ieeRate());
        BigDecimal minimumIee = totalKwh.multiply(taxRate.ieeMinimumEuroPerMwh()).divide(ONE_THOUSAND, 12, RoundingMode.HALF_UP);
        BigDecimal iee = money(calculatedIee.max(minimumIee));

        BigDecimal vatBase = energy.add(powerP1).add(powerP2).add(rental).add(iee);
        BigDecimal vat = money(vatBase.multiply(taxRate.vatRate()));
        BigDecimal total = energy.add(powerP1).add(powerP2).add(rental).add(iee).add(vat);

        return new BillBreakdown(period, invoiceDate, days, totalKwh, energy, powerP1, powerP2,
                rental, iee, taxRate.ieeRate(), vat, taxRate.vatRate(), total, List.copyOf(hourlyLines));
    }

    private static void validatePower(BigDecimal powerKw, String period) {
        if (powerKw == null || powerKw.signum() < 0 || powerKw.compareTo(MAX_PVPC_POWER_KW) > 0) {
            throw new IllegalArgumentException("La potencia " + period + " debe estar entre 0 y 10 kW para este cálculo PVPC.");
        }
    }

    static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
