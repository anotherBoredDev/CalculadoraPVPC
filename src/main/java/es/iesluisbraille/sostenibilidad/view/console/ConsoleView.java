package es.iesluisbraille.sostenibilidad.view.console;

import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.PricingMode;
import es.iesluisbraille.sostenibilidad.view.shared.BillSummaryFormatter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZonedDateTime;

public final class ConsoleView {
    public void printWelcome(PricingMode pricingMode) {
        System.out.println("Estimador de factura eléctrica PVPC 2.0TD (Península)");
        System.out.println("El periodo de consumo se obtiene del primer y último intervalo del CSV.");
        System.out.println("Se excluyen descuento y financiación del bono social, autoconsumo, servicios añadidos y ajustes no recurrentes.");
        if (pricingMode.isDemo()) {
            System.out.println("MODO DEMOSTRACIÓN: los precios horarios son ficticios; el resultado no es una factura real.");
        }
    }

    public void printPrompt(String prompt) {
        System.out.print(prompt);
    }

    public void printBill(CalculationResult result, BigDecimal powerP1, BigDecimal powerP2, boolean meterRented) {
        System.out.println();
        System.out.print(BillSummaryFormatter.format(result.bill(), powerP1, powerP2, meterRented,
                result.detailCsvPath(), result.pricingMode()));
    }

    public void printLatestPrice(ZonedDateTime localTimestamp, BigDecimal euroPerKwh) {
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
}
