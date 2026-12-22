package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import es.iesluisbraille.sostenibilidad.model.PowerRate;
import es.iesluisbraille.sostenibilidad.model.TaxRate;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class BillCalculator {
    private static final BigDecimal MAX_PVPC_POWER_KW = BigDecimal.TEN;
    private static final BigDecimal ONE_THOUSAND = BigDecimal.valueOf(1000);
    private static final int DIVISION_SCALE = 12;
    private static final int MONEY_SCALE = 2;

    private final RatesProvider ratesProvider;

    public BillCalculator(RatesProvider ratesProvider) {
        this.ratesProvider = Objects.requireNonNull(ratesProvider, "ratesProvider");
    }

    public BillBreakdown calculate(BillingPeriod period,
                                   List<ConsumptionEntry> consumptions,
                                   Map<Instant, BigDecimal> pricesEuroPerKwh,
                                   BigDecimal powerP1Kw,
                                   BigDecimal powerP2Kw,
                                   LocalDate issueDate,
                                   BigDecimal meterRentalEuroPerDay) throws IOException {
        validatePower(powerP1Kw, "P1");
        validatePower(powerP2Kw, "P2");
        if (issueDate == null) {
            throw new IllegalArgumentException("La fecha de emisión de la factura es obligatoria.");
        }
        if (meterRentalEuroPerDay != null && meterRentalEuroPerDay.signum() < 0) {
            throw new IllegalArgumentException("El alquiler diario del contador debe ser no negativo.");
        }

        EnergyTotals energyTotals = calculateEnergy(consumptions, pricesEuroPerKwh);
        long days = period.billingDays();
        BigDecimal powerP1 = calculatePowerTerm(period.localStartDate(), days, powerP1Kw, true);
        BigDecimal powerP2 = calculatePowerTerm(period.localStartDate(), days, powerP2Kw, false);
        BigDecimal rental = meterRentalEuroPerDay == null
                ? BigDecimal.ZERO
                : money(meterRentalEuroPerDay.multiply(BigDecimal.valueOf(days)));

        TaxTotals taxes = calculateTaxes(issueDate, energyTotals, powerP1, powerP2, rental);
        BigDecimal total = energyTotals.euro().add(powerP1).add(powerP2).add(rental)
                .add(taxes.iee()).add(taxes.vat());

        return new BillBreakdown(period, issueDate, days, energyTotals.kwh(), energyTotals.euro(),
                powerP1, powerP2, rental, taxes.iee(), taxes.ieeRate(), taxes.vat(), taxes.vatRate(),
                total, List.copyOf(energyTotals.hourlyLines()));
    }

    private EnergyTotals calculateEnergy(List<ConsumptionEntry> consumptions,
                                         Map<Instant, BigDecimal> pricesEuroPerKwh) {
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
        return new EnergyTotals(totalKwh, money(rawEnergyCost), hourlyLines);
    }

    private BigDecimal calculatePowerTerm(LocalDate billingStart, long days, BigDecimal powerKw, boolean p1) throws IOException {
        BigDecimal accumulated = BigDecimal.ZERO;
        for (long day = 0; day < days; day++) {
            LocalDate applicableDate = billingStart.plusDays(day);
            PowerRate rate = ratesProvider.powerRateFor(applicableDate);
            BigDecimal yearlyRate = p1 ? rate.p1EuroPerKwYear() : rate.p2EuroPerKwYear();
            BigDecimal divisor = BigDecimal.valueOf(applicableDate.lengthOfYear());
            accumulated = accumulated.add(powerKw.multiply(yearlyRate).divide(divisor, DIVISION_SCALE, RoundingMode.HALF_UP));
        }
        return money(accumulated);
    }

    private TaxTotals calculateTaxes(LocalDate issueDate, EnergyTotals energy,
                                     BigDecimal powerP1, BigDecimal powerP2, BigDecimal rental) throws IOException {
        TaxRate taxRate = ratesProvider.taxRateFor(issueDate);
        BigDecimal energyAndPower = energy.euro().add(powerP1).add(powerP2);
        BigDecimal calculatedIee = energyAndPower.multiply(taxRate.ieeRate());
        BigDecimal minimumIee = energy.kwh().multiply(taxRate.ieeMinimumEuroPerMwh())
                .divide(ONE_THOUSAND, DIVISION_SCALE, RoundingMode.HALF_UP);
        BigDecimal iee = money(calculatedIee.max(minimumIee));
        BigDecimal vat = money(energyAndPower.add(rental).add(iee).multiply(taxRate.vatRate()));
        return new TaxTotals(iee, taxRate.ieeRate(), vat, taxRate.vatRate());
    }

    private static void validatePower(BigDecimal powerKw, String period) {
        if (powerKw == null || powerKw.signum() < 0 || powerKw.compareTo(MAX_PVPC_POWER_KW) > 0) {
            throw new IllegalArgumentException("La potencia " + period + " debe estar entre 0 y 10 kW para este cálculo PVPC.");
        }
    }

    static BigDecimal money(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private record EnergyTotals(BigDecimal kwh, BigDecimal euro, List<BillBreakdown.HourlyLine> hourlyLines) {
    }

    private record TaxTotals(BigDecimal iee, BigDecimal ieeRate, BigDecimal vat, BigDecimal vatRate) {
    }
}
