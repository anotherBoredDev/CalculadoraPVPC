package es.iesluisbraille.sostenibilidad;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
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
        var localTimestamp = latest.timestamp().atZone(BillingPeriod.ZONE);
        System.out.println("Último precio horario PVPC publicado por ESIOS para la península:");
        System.out.println("Hora de inicio: " + localTimestamp);
        System.out.println("Precio energía: " + latest.euroPerKwh().setScale(5, RoundingMode.HALF_UP).toPlainString() + " €/kWh");
        System.out.println("Es el último intervalo publicado disponible; no es una cotización en tiempo real por segundo.");
    }

    static BillBreakdown run(Scanner scanner, boolean demoMode) throws IOException, InterruptedException {
        System.out.println("Estimador de factura eléctrica PVPC 2.0TD (Península)");
        System.out.println("El periodo de consumo se obtiene del primer y último intervalo del CSV.");
        System.out.println("Se excluyen descuento y financiación del bono social, autoconsumo, servicios añadidos y ajustes no recurrentes.");
        if (demoMode) {
            System.out.println("MODO DEMOSTRACIÓN: los precios horarios son ficticios; el resultado no es una factura real.");
        }

        System.out.print("Ruta al fichero CSV de consumo: ");
        Path csvPath = Path.of(scanner.nextLine().trim()).toAbsolutePath().normalize();
        System.out.print("Potencia contratada P1 (kW): ");
        BigDecimal powerP1 = readPower(scanner.nextLine(), "P1");
        System.out.print("Potencia contratada P2 (kW): ");
        BigDecimal powerP2 = readPower(scanner.nextLine(), "P2");
        System.out.print("¿El contador está alquilado? (s/n): ");
        boolean meterRented = readYesNo(scanner.nextLine());
        BigDecimal meterRentalDaily = null;
        if (meterRented) {
            System.out.print("Alquiler del contador (€/día, antes de impuestos): ");
            meterRentalDaily = readNonNegativeDecimal(scanner.nextLine(), "alquiler diario antes de impuestos");
        }
        System.out.print("Fecha de emisión de la factura (AAAA-MM-DD): ");
        LocalDate invoiceDate = readInvoiceDate(scanner.nextLine());

        var consumptions = new CsvConsumptionReader().read(csvPath);
        BillingPeriod period = new CsvBillingPeriodValidator().validate(consumptions);
        Map<java.time.Instant, BigDecimal> prices;
        if (demoMode) {
            prices = new DemoPriceProvider().pricesFor(period);
        } else {
            String token = EsiosTokenProvider.loadToken();
            prices = new EsiosClient(token).fetchPricesEuroPerKwh(period);
        }

        OfficialRatesProvider ratesProvider = new OfficialRatesProvider();
        BillBreakdown bill = new BillCalculator(ratesProvider).calculate(period, consumptions, prices,
                powerP1, powerP2, invoiceDate, meterRentalDaily);
        Path detailPath = new HourlyDetailCsvWriter().writeNextToInput(csvPath, bill);
        printBill(bill, powerP1, powerP2, meterRented, detailPath, demoMode);
        return bill;
    }

    private static void printBill(BillBreakdown bill, BigDecimal powerP1, BigDecimal powerP2,
                                  boolean meterRented, Path detailPath, boolean demoMode) {
        System.out.println();
        System.out.println("--- Desglose estimado ---");
        System.out.println("Periodo de consumo: " + bill.period().startInclusive().atZone(BillingPeriod.ZONE)
                + " — " + bill.period().endExclusive().atZone(BillingPeriod.ZONE) + " (fin exclusivo)");
        System.out.println("Emisión de factura: " + bill.invoiceDate());
        System.out.println("Intervalos horarios: " + bill.hourlyLines().size());
        System.out.println("Días facturados: " + bill.billingDays());
        System.out.println("Consumo total: " + bill.totalConsumptionKwh().stripTrailingZeros().toPlainString() + " kWh");
        System.out.println("Potencia P1 contratada: " + powerP1.stripTrailingZeros().toPlainString() + " kW");
        System.out.println("  Término de potencia P1: " + euros(bill.powerP1Euro()));
        System.out.println("Potencia P2 contratada: " + powerP2.stripTrailingZeros().toPlainString() + " kW");
        System.out.println("  Término de potencia P2: " + euros(bill.powerP2Euro()));
        System.out.println("Término de energía PVPC: " + euros(bill.energyEuro()));
        BigDecimal electricitySubtotal = bill.energyEuro().add(bill.powerP1Euro()).add(bill.powerP2Euro());
        System.out.println("Subtotal de energía y potencia: " + euros(electricitySubtotal));
        System.out.println("Base del impuesto eléctrico: " + euros(electricitySubtotal));
        System.out.println("Impuesto eléctrico (" + percent(bill.electricityTaxRate()) + "): " + euros(bill.electricityTaxEuro()));
        if (meterRented) {
            System.out.println("Alquiler del contador (antes de impuestos): " + euros(bill.meterRentalEuro()));
        } else {
            System.out.println("Alquiler del contador: 0,00 € (contador no alquilado)");
        }
        BigDecimal vatBase = electricitySubtotal.add(bill.electricityTaxEuro()).add(bill.meterRentalEuro());
        System.out.println("Base del IVA: " + euros(vatBase));
        System.out.println("IVA (" + percent(bill.vatRate()) + "): " + euros(bill.vatEuro()));
        System.out.println("TOTAL ESTIMADO: " + euros(bill.totalEuro()));
        System.out.println("Detalle horario: " + detailPath);
        System.out.println("No incluye conceptos excluidos ni cargos particulares de cada comercializadora.");
        if (demoMode) {
            System.out.println("ATENCIÓN: el precio PVPC del modo demo es ficticio; no uses este total como factura real.");
        }
    }

    private static String euros(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString() + " €";
    }

    private static String percent(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
    }

    private static BigDecimal readPower(String text, String period) {
        BigDecimal value = readNonNegativeDecimal(text, "potencia " + period);
        if (value.compareTo(BigDecimal.TEN) > 0) {
            throw new IllegalArgumentException("La potencia " + period + " no puede superar 10 kW en PVPC 2.0TD.");
        }
        return value;
    }

    private static BigDecimal readNonNegativeDecimal(String text, String label) {
        try {
            BigDecimal value = new BigDecimal(text.trim().replace(',', '.'));
            if (value.signum() < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("El dato de " + label + " debe ser un número no negativo.");
        }
    }

    private static boolean readYesNo(String text) {
        String answer = text.trim().toLowerCase(Locale.ROOT);
        if (answer.equals("s") || answer.equals("si") || answer.equals("sí")) {
            return true;
        }
        if (answer.equals("n") || answer.equals("no")) {
            return false;
        }
        throw new IllegalArgumentException("Responde sí o no para indicar si el contador está alquilado.");
    }

    private static LocalDate readInvoiceDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("La fecha de emisión debe tener el formato AAAA-MM-DD, por ejemplo 2026-11-05.");
        }
    }
}
