package es.iesluisbraille.sostenibilidad.view.shared;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.PricingMode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;

/** Formateo del desglose estimado compartido por la consola y la GUI. */
public final class BillSummaryFormatter {
    private BillSummaryFormatter() {
    }

    public static String format(BillBreakdown bill, BigDecimal powerP1, BigDecimal powerP2,
                                boolean meterRented, Path detailPath, PricingMode pricingMode) {
        StringBuilder out = new StringBuilder();
        out.append("--- Desglose estimado ---").append(System.lineSeparator());
        out.append("Periodo de consumo: ").append(bill.period().startInclusive().atZone(BillingPeriod.ZONE))
                .append(" – ").append(bill.period().endExclusive().atZone(BillingPeriod.ZONE))
                .append(" (fin exclusivo)").append(System.lineSeparator());
        out.append("Emisión de factura: ").append(bill.issueDate()).append(System.lineSeparator());
        out.append("Intervalos horarios: ").append(bill.hourlyLines().size()).append(System.lineSeparator());
        out.append("Días facturados: ").append(bill.billingDays()).append(System.lineSeparator());
        out.append("Consumo total: ").append(bill.totalConsumptionKwh().stripTrailingZeros().toPlainString()).append(" kWh").append(System.lineSeparator());
        out.append("Potencia P1 contratada: ").append(powerP1.stripTrailingZeros().toPlainString()).append(" kW").append(System.lineSeparator());
        out.append("  Término de potencia P1: ").append(euros(bill.powerP1Euro())).append(System.lineSeparator());
        out.append("Potencia P2 contratada: ").append(powerP2.stripTrailingZeros().toPlainString()).append(" kW").append(System.lineSeparator());
        out.append("  Término de potencia P2: ").append(euros(bill.powerP2Euro())).append(System.lineSeparator());
        out.append("Término de energía PVPC: ").append(euros(bill.energyEuro())).append(System.lineSeparator());
        BigDecimal electricitySubtotal = bill.energyEuro().add(bill.powerP1Euro()).add(bill.powerP2Euro());
        out.append("Subtotal de energía y potencia: ").append(euros(electricitySubtotal)).append(System.lineSeparator());
        out.append("Base del impuesto eléctrico: ").append(euros(electricitySubtotal)).append(System.lineSeparator());
        out.append("Impuesto eléctrico (").append(percent(bill.ieeRate())).append("): ").append(euros(bill.ieeEuro())).append(System.lineSeparator());
        if (meterRented) {
            out.append("Alquiler del contador (antes de impuestos): ").append(euros(bill.meterRentalEuro())).append(System.lineSeparator());
        } else {
            out.append("Alquiler del contador: 0,00 € (contador no alquilado)").append(System.lineSeparator());
        }
        BigDecimal vatBase = electricitySubtotal.add(bill.ieeEuro()).add(bill.meterRentalEuro());
        out.append("Base del IVA: ").append(euros(vatBase)).append(System.lineSeparator());
        out.append("IVA (").append(percent(bill.vatRate())).append("): ").append(euros(bill.vatEuro())).append(System.lineSeparator());
        out.append("TOTAL ESTIMADO: ").append(euros(bill.totalEuro())).append(System.lineSeparator());
        if (detailPath != null) {
            out.append("Detalle horario: ").append(detailPath).append(System.lineSeparator());
        }
        out.append("No incluye conceptos excluidos ni cargos particulares de cada comercializadora.").append(System.lineSeparator());
        if (pricingMode.isDemo()) {
            out.append("ATENCIÓN: el precio PVPC del modo demo es ficticio; no uses este total como factura real.").append(System.lineSeparator());
        }
        return out.toString();
    }

    static String euros(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString() + " €";
    }

    static String percent(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
    }
}
