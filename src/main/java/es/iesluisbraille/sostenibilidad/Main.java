package es.iesluisbraille.sostenibilidad;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        boolean demoMode = args.length == 1 && args[0].equalsIgnoreCase("--demo");
        boolean latestMode = args.length == 1 && args[0].equalsIgnoreCase("--actual");
        if (args.length > 0 && !demoMode && !latestMode) {
            System.err.println("Uso: java -jar CalculadoraPvpc.jar [--demo | --actual]");
            System.exit(2);
        }

        try {
            if (latestMode) {
                printLatestAvailablePrice();
            } else {
                try (Scanner scanner = new Scanner(System.in)) {
                    run(scanner, demoMode);
                }
            }
        } catch (IOException | InterruptedException | IllegalArgumentException exception) {
            System.err.println("No se pudo completar el cálculo: " + exception.getMessage());
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            System.exit(1);
        }
    }

    private static void printLatestAvailablePrice() throws IOException, InterruptedException {
        EsiosClient.HourlyPrice latest = new EsiosClient(EsiosTokenProvider.loadToken()).fetchLatestAvailablePrice();
        var localTimestamp = latest.timestamp().atZone(MonthConsumptionValidator.ZONE);
        System.out.println("Último precio horario PVPC publicado por ESIOS para la península:");
        System.out.println("Hora de inicio: " + localTimestamp);
        System.out.println("Precio energía: " + latest.euroPerKwh().setScale(5, RoundingMode.HALF_UP).toPlainString() + " €/kWh");
        System.out.println("Es el último intervalo publicado disponible; no es una cotización en tiempo real por segundo.");
    }

    static void run(Scanner scanner, boolean demoMode) throws IOException, InterruptedException {
        System.out.println("Calculadora de coste de energía PVPC");
        System.out.println("Este programa calcula solo energía; no calcula una factura completa.");
        if (demoMode) {
            System.out.println("MODO DEMOSTRACIÓN: los precios son ficticios y no representan el PVPC real.");
        }

        System.out.print("Mes a consultar (formato AAAA-MM): ");
        YearMonth month;
        try {
            month = YearMonth.parse(scanner.nextLine().trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("El mes debe escribirse con el formato AAAA-MM, por ejemplo 2026-10.");
        }

        System.out.print("Ruta al fichero CSV de consumo: ");
        Path csvPath = Path.of(scanner.nextLine().trim()).toAbsolutePath().normalize();
        System.out.print("Potencia contratada P1 (kW, dato informativo): ");
        BigDecimal powerP1 = readNonNegativeDecimal(scanner.nextLine(), "potencia P1");
        System.out.print("Potencia contratada P2 (kW, dato informativo): ");
        BigDecimal powerP2 = readNonNegativeDecimal(scanner.nextLine(), "potencia P2");

        var consumptions = new CsvConsumptionReader().read(csvPath);
        new MonthConsumptionValidator().validate(month, consumptions);
        Map<java.time.Instant, BigDecimal> prices;
        if (demoMode) {
            prices = new DemoPriceProvider().pricesFor(month);
        } else {
            String token = EsiosTokenProvider.loadToken();
            prices = new EsiosClient(token).fetchPricesEuroPerKwh(month);
        }

        var result = new EnergyCostCalculator().calculate(consumptions, prices);
        System.out.println();
        System.out.println("--- Resultado ---");
        System.out.println("Periodo: " + month);
        System.out.println("Intervalos de consumo: " + consumptions.size());
        System.out.println("Consumo total: " + result.totalConsumptionKwh().stripTrailingZeros().toPlainString() + " kWh");
        System.out.println("Potencia P1: " + powerP1.stripTrailingZeros().toPlainString() + " kW (informativa; no incluida)");
        System.out.println("Potencia P2: " + powerP2.stripTrailingZeros().toPlainString() + " kW (informativa; no incluida)");
        System.out.println("Coste de energía PVPC: " + result.energyCostEuro().setScale(2, RoundingMode.HALF_UP).toPlainString() + " €");
        System.out.println("No incluye potencia, impuestos, alquiler del contador ni otros conceptos.");
    }

    private static BigDecimal readNonNegativeDecimal(String text, String label) {
        try {
            BigDecimal value = new BigDecimal(text.trim().replace(',', '.'));
            if (value.signum() < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("La " + label + " debe ser un número no negativo.");
        }
    }
}
