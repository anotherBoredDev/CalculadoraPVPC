package es.iesluisbraille.sostenibilidad.view.console;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;

public final class ConsoleView {
    public void printWelcome(boolean demoMode) {
        System.out.println("Estimador de factura eléctrica PVPC 2.0TD (Península)");
        System.out.println("El periodo de consumo se obtiene del primer y último intervalo del CSV.");
        System.out.println("Se excluyen descuento y financiación del bono social, autoconsumo, servicios añadidos y ajustes no recurrentes.");
        if (demoMode) {
            System.out.println("MODO DEMOSTRACIÓN: los precios horarios son ficticios; el resultado no es una factura real.");
        }
    }

    public void printPrompt(String prompt) {
        System.out.print(prompt);
    }

    public void printBill(BillBreakdown bill, BigDecimal powerP1, BigDecimal powerP2,
                          boolean meterRented, Path detailPath, boolean demoMode) {
        System.out.println();
        System.out.print(formatBill(bill, powerP1, powerP2, meterRented, detailPath, demoMode));
    }

    public void printLatestPrice(java.time.ZonedDateTime localTimestamp, BigDecimal euroPerKwh) {
        System.out.println("Último precio horario PVPC publicado por ESIOS para la península:");
        System.out.println("Hora de inicio: " + localTimestamp);
        System.out.println("Precio energía: " + euroPerKwh.setScale(5, RoundingMode.HALF_UP).toPlainString() + " €/kWh");
        System.out.println("Es el último intervalo publicado disponible; no es una cotización en tiempo real por segundo.");
    }

    public void printError(String message) {
        System.err.println("No se pudo completar el cálculo: " + message);
    }

    public void printUsage() {
        System.err.println("Uso: java -jar CalculadoraPvpc.jar [--consola [--demo|--actual] | --demo | --actual]");
    }

    public static String formatBill(BillBreakdown bill, BigDecimal powerP1, BigDecimal powerP2,
                                    boolean meterRented, Path detailPath, boolean demoMode) {
        StringBuilder out = new StringBuilder();
        out.append("--- Desglose estimado ---").append(System.lineSeparator());
        out.append("Periodo de consumo: ").append(bill.period().startInclusive().atZone(BillingPeriod.ZONE))
                .append(" – ").append(bill.period().endExclusive().atZone(BillingPeriod.ZONE))
                .append(" (fin exclusivo)").append(System.lineSeparator());
        out.append("Emisión de factura: ").append(bill.invoiceDate()).append(System.lineSeparator());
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
        out.append("Impuesto eléctrico (").append(percent(bill.electricityTaxRate())).append("): ").append(euros(bill.electricityTaxEuro())).append(System.lineSeparator());
        if (meterRented) {
            out.append("Alquiler del contador (antes de impuestos): ").append(euros(bill.meterRentalEuro())).append(System.lineSeparator());
        } else {
            out.append("Alquiler del contador: 0,00 € (contador no alquilado)").append(System.lineSeparator());
        }
        BigDecimal vatBase = electricitySubtotal.add(bill.electricityTaxEuro()).add(bill.meterRentalEuro());
        out.append("Base del IVA: ").append(euros(vatBase)).append(System.lineSeparator());
        out.append("IVA (").append(percent(bill.vatRate())).append("): ").append(euros(bill.vatEuro())).append(System.lineSeparator());
        out.append("TOTAL ESTIMADO: ").append(euros(bill.totalEuro())).append(System.lineSeparator());
        if (detailPath != null) {
            out.append("Detalle horario: ").append(detailPath).append(System.lineSeparator());
        }
        out.append("No incluye conceptos excluidos ni cargos particulares de cada comercializadora.").append(System.lineSeparator());
        if (demoMode) {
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
