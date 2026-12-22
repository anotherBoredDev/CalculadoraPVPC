package es.iesluisbraille.sostenibilidad.controller.console;

import es.iesluisbraille.sostenibilidad.infrastructure.EsiosClient;
import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.service.BillEstimationService;
import es.iesluisbraille.sostenibilidad.view.console.ConsoleView;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Scanner;

public class ConsoleController {
    private final BillEstimationService estimationService;
    private final ConsoleView view;

    public ConsoleController() {
        this(new BillEstimationService(), new ConsoleView());
    }

    public ConsoleController(BillEstimationService estimationService, ConsoleView view) {
        this.estimationService = estimationService;
        this.view = view;
    }

    public void run(String[] args) {
        boolean demoMode = hasDemoFlag(args);
        boolean latestMode = hasActualFlag(args);

        if (!isSupportedConsoleArgs(args)) {
            view.printUsage();
            System.exit(2);
        }

        try {
            if (latestMode) {
                showLatestPrice();
            } else {
                try (Scanner scanner = new Scanner(System.in)) {
                    runBillFlow(scanner, demoMode);
                }
            }
        } catch (IOException | InterruptedException | IllegalArgumentException exception) {
            view.printError(exception.getMessage());
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            System.exit(1);
        }
    }

    public BillBreakdown runBillFlow(Scanner scanner, boolean demoMode) throws IOException, InterruptedException {
        view.printWelcome(demoMode);

        view.printPrompt("Ruta al fichero CSV de consumo: ");
        Path csvPath = Path.of(scanner.nextLine().trim()).toAbsolutePath().normalize();
        view.printPrompt("Potencia contratada P1 (kW): ");
        BigDecimal powerP1 = readPower(scanner.nextLine(), "P1");
        view.printPrompt("Potencia contratada P2 (kW): ");
        BigDecimal powerP2 = readPower(scanner.nextLine(), "P2");
        view.printPrompt("¿El contador está alquilado? (s/n): ");
        boolean meterRented = readYesNo(scanner.nextLine());
        BigDecimal meterRentalDaily = null;
        if (meterRented) {
            view.printPrompt("Alquiler del contador (€/día, antes de impuestos): ");
            meterRentalDaily = readNonNegativeDecimal(scanner.nextLine(), "alquiler diario antes de impuestos");
        }
        view.printPrompt("Fecha de emisión de la factura (AAAA-MM-DD): ");
        LocalDate invoiceDate = readInvoiceDate(scanner.nextLine());

        CalculationResult result = estimationService.calculateBill(csvPath, powerP1, powerP2, meterRented, meterRentalDaily, invoiceDate, demoMode);
        view.printBill(result.bill(), powerP1, powerP2, meterRented, result.detailCsvPath(), demoMode);
        return result.bill();
    }

    private void showLatestPrice() throws IOException, InterruptedException {
        EsiosClient.HourlyPrice latest = estimationService.fetchLatestAvailablePrice();
        view.printLatestPrice(latest.timestamp().atZone(BillingPeriod.ZONE), latest.euroPerKwh());
    }

    public static boolean shouldLaunchGui(String[] args) {
        return args == null || args.length == 0;
    }

    public static boolean isSupportedConsoleArgs(String[] args) {
        boolean consoleMode = hasConsoleFlag(args);
        boolean demoMode = hasDemoFlag(args);
        boolean latestMode = hasActualFlag(args);
        int known = (consoleMode ? 1 : 0) + (demoMode ? 1 : 0) + (latestMode ? 1 : 0);
        if (args == null) {
            return false;
        }
        if (known != args.length) {
            return false;
        }
        if (demoMode && latestMode) {
            return false;
        }
        if (consoleMode) {
            return true;
        }
        return (demoMode || latestMode) && args.length == 1;
    }

    private static boolean hasConsoleFlag(String[] args) {
        return java.util.Arrays.stream(args == null ? new String[0] : args).anyMatch(arg -> arg.equalsIgnoreCase("--consola"));
    }

    private static boolean hasDemoFlag(String[] args) {
        return java.util.Arrays.stream(args == null ? new String[0] : args).anyMatch(arg -> arg.equalsIgnoreCase("--demo"));
    }

    private static boolean hasActualFlag(String[] args) {
        return java.util.Arrays.stream(args == null ? new String[0] : args).anyMatch(arg -> arg.equalsIgnoreCase("--actual"));
    }

    public static BigDecimal readPower(String text, String period) {
        BigDecimal value = readNonNegativeDecimal(text, "potencia " + period);
        if (value.compareTo(BigDecimal.TEN) > 0) {
            throw new IllegalArgumentException("La potencia " + period + " no puede superar 10 kW en PVPC 2.0TD.");
        }
        return value;
    }

    public static BigDecimal readNonNegativeDecimal(String text, String label) {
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

    public static boolean readYesNo(String text) {
        String answer = text.trim().toLowerCase(Locale.ROOT);
        if (answer.equals("s") || answer.equals("si") || answer.equals("sí")) {
            return true;
        }
        if (answer.equals("n") || answer.equals("no")) {
            return false;
        }
        throw new IllegalArgumentException("Responde sí o no para indicar si el contador está alquilado.");
    }

    public static LocalDate readInvoiceDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("La fecha de emisión debe tener el formato AAAA-MM-DD, por ejemplo 2026-11-05.");
        }
    }
}
