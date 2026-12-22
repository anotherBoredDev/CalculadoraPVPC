package es.iesluisbraille.sostenibilidad.controller.console;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillCalculationRequest;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;
import es.iesluisbraille.sostenibilidad.model.PricingMode;
import es.iesluisbraille.sostenibilidad.service.BillEstimationService;
import es.iesluisbraille.sostenibilidad.view.console.ConsoleView;
import es.iesluisbraille.sostenibilidad.view.shared.BillInputParser;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Scanner;

public class ConsoleController {
    private final BillEstimationService estimationService;
    private final ConsoleView view;

    public ConsoleController(BillEstimationService estimationService, ConsoleView view) {
        this.estimationService = estimationService;
        this.view = view;
    }

    public void run(String[] args) {
        ConsoleArgs parsed = ConsoleArgs.parse(args);
        if (parsed == null) {
            view.printUsage();
            System.exit(2);
            return;
        }

        try {
            if (parsed.latestPriceMode()) {
                showLatestPrice();
            } else {
                try (Scanner scanner = new Scanner(System.in)) {
                    runBillFlow(scanner, parsed.pricingMode());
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

    public BillBreakdown runBillFlow(Scanner scanner, PricingMode pricingMode) throws IOException, InterruptedException {
        view.printWelcome(pricingMode);

        view.printPrompt("Ruta al fichero CSV de consumo: ");
        Path csvPath = Path.of(scanner.nextLine().trim()).toAbsolutePath().normalize();
        view.printPrompt("Potencia contratada P1 (kW): ");
        BigDecimal powerP1 = BillInputParser.readPower(scanner.nextLine(), "P1");
        view.printPrompt("Potencia contratada P2 (kW): ");
        BigDecimal powerP2 = BillInputParser.readPower(scanner.nextLine(), "P2");
        view.printPrompt("¿El contador está alquilado? (s/n): ");
        boolean meterRented = BillInputParser.readYesNo(scanner.nextLine());
        BigDecimal meterRentalDaily = null;
        if (meterRented) {
            view.printPrompt("Alquiler del contador (€/día, antes de impuestos): ");
            meterRentalDaily = BillInputParser.readNonNegativeDecimal(scanner.nextLine(), "alquiler diario antes de impuestos");
        }
        view.printPrompt("Fecha de emisión de la factura (AAAA-MM-DD): ");
        LocalDate issueDate = BillInputParser.readIssueDate(scanner.nextLine());

        BillCalculationRequest request = new BillCalculationRequest(csvPath, powerP1, powerP2,
                meterRented, meterRentalDaily, issueDate, pricingMode);
        CalculationResult result = estimationService.calculateBill(request);
        view.printBill(result, powerP1, powerP2, meterRented);
        return result.bill();
    }

    private void showLatestPrice() throws IOException, InterruptedException {
        LatestPublishedPrice latest = estimationService.fetchLatestAvailablePrice();
        view.printLatestPrice(latest.timestamp().atZone(BillingPeriod.ZONE), latest.euroPerKwh());
    }
}
