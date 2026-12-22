package es.iesluisbraille.sostenibilidad.controller.gui;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillCalculationRequest;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;
import es.iesluisbraille.sostenibilidad.service.BillEstimationService;
import es.iesluisbraille.sostenibilidad.service.FolderOpener;
import es.iesluisbraille.sostenibilidad.view.gui.PvpcGuiView;
import es.iesluisbraille.sostenibilidad.view.shared.BillInputParser;
import es.iesluisbraille.sostenibilidad.view.shared.BillSummaryFormatter;
import javafx.concurrent.Task;
import javafx.scene.chart.XYChart;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class GuiController {
    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final PvpcGuiView view;
    private final BillEstimationService estimationService;
    private final FolderOpener folderOpener;
    private Path lastDetailPath;

    public GuiController(PvpcGuiView view, BillEstimationService estimationService, FolderOpener folderOpener) {
        this.view = view;
        this.estimationService = estimationService;
        this.folderOpener = folderOpener;
    }

    public void initialize(Stage stage) {
        view.getRentedCheck().selectedProperty().addListener((obs, oldValue, selected) -> {
            view.getRentalDailyField().setDisable(!selected);
            if (!selected) {
                view.getRentalDailyField().clear();
            }
        });
        view.getBrowseButton().setOnAction(e -> chooseCsv(stage));
        view.getLatestButton().setOnAction(e -> consultLatestPrice());
        view.getCalculateButton().setOnAction(e -> calculate());
        view.getOpenFolderButton().setOnAction(e -> openDetailFolder());
    }

    private void chooseCsv(Stage stage) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Seleccionar CSV de consumo");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File initial = view.getCsvPathField().getText().isBlank() ? new File(".") : new File(view.getCsvPathField().getText()).getParentFile();
        if (initial != null && initial.exists()) {
            chooser.setInitialDirectory(initial);
        }
        File selected = chooser.showOpenDialog(stage);
        if (selected != null) {
            view.getCsvPathField().setText(selected.getAbsolutePath());
        }
    }

    private void consultLatestPrice() {
        view.getLatestButton().setDisable(true);
        view.getStatusLabel().setText("Consultando último precio publicado en ESIOS...");
        runBackground("pvpc-latest-price", estimationService::fetchLatestAvailablePrice,
                this::showLatestPrice,
                failure -> {
                    view.getStatusLabel().setText("No se pudo consultar el precio actual: " + rootMessage(failure));
                    view.getLatestPriceLabel().setText("Consulta fallida.");
                    view.getLatestButton().setDisable(false);
                });
    }

    private void showLatestPrice(LatestPublishedPrice latest) {
        view.getLatestPriceLabel().setText("Hora de inicio: " + latest.timestamp().atZone(BillingPeriod.ZONE)
                + " | Precio: " + latest.euroPerKwh().setScale(5, RoundingMode.HALF_UP).toPlainString() + " €/kWh"
                + " | Último intervalo publicado (no tiempo real).");
        view.getStatusLabel().setText("Último precio publicado consultado correctamente.");
        view.getLatestButton().setDisable(false);
    }

    private void calculate() {
        final BillCalculationRequest request;
        try {
            request = readForm();
        } catch (IllegalArgumentException ex) {
            view.getStatusLabel().setText("Revisa los datos: " + ex.getMessage());
            return;
        }

        view.getCalculateButton().setDisable(true);
        view.getStatusLabel().setText(request.pricingMode().isDemo()
                ? "Calculando estimación con precios demo..."
                : "Consultando ESIOS y calculando estimación...");
        runBackground("pvpc-calculate", () -> estimationService.calculateBill(request),
                result -> {
                    showResult(result, request);
                    view.getStatusLabel().setText("Estimación calculada correctamente.");
                    view.getCalculateButton().setDisable(false);
                },
                failure -> {
                    view.getStatusLabel().setText("No se pudo completar el cálculo: " + rootMessage(failure));
                    view.getCalculateButton().setDisable(false);
                });
    }

    private BillCalculationRequest readForm() {
        String csvText = view.getCsvPathField().getText().trim();
        if (csvText.isEmpty()) {
            throw new IllegalArgumentException("Selecciona un fichero CSV de consumo.");
        }
        Path csvPath = Path.of(csvText).toAbsolutePath().normalize();
        BigDecimal p1 = BillInputParser.readPower(view.getP1Field().getText(), "P1");
        BigDecimal p2 = BillInputParser.readPower(view.getP2Field().getText(), "P2");
        boolean rented = view.getRentedCheck().isSelected();
        BigDecimal rentalDaily = rented
                ? BillInputParser.readNonNegativeDecimal(view.getRentalDailyField().getText(), "alquiler diario antes de impuestos")
                : null;
        return new BillCalculationRequest(csvPath, p1, p2, rented, rentalDaily,
                BillInputParser.readIssueDate(view.getIssueDateField().getText()),
                view.getSelectedPricingMode());
    }

    private void showResult(CalculationResult result, BillCalculationRequest request) {
        BillBreakdown bill = result.bill();
        view.getSummaryArea().setText(BillSummaryFormatter.format(bill, request.powerP1Kw(),
                request.powerP2Kw(), request.meterRented(), result.detailCsvPath(), result.pricingMode()));
        view.getDetailPathLabel().setText(result.detailCsvPath().toString());
        lastDetailPath = result.detailCsvPath();
        view.getOpenFolderButton().setDisable(false);
        showPriceChart(result);
    }

    private void showPriceChart(CalculationResult result) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(result.pricingMode().isDemo() ? "PVPC demo (ficticio) €/kWh" : "PVPC real €/kWh");
        int index = 0;
        for (BillBreakdown.HourlyLine line : result.bill().hourlyLines()) {
            String label = line.timestamp().atZone(BillingPeriod.ZONE).format(HOUR_FORMAT);
            if (result.bill().hourlyLines().size() > 120 && index % 6 != 0 && index != result.bill().hourlyLines().size() - 1) {
                label = "";
            }
            series.getData().add(new XYChart.Data<>(label, line.priceEuroPerKwh()));
            index++;
        }
        view.getPriceChart().getData().setAll(series);
    }

    private void openDetailFolder() {
        if (lastDetailPath == null) {
            return;
        }
        Path folder = lastDetailPath.getParent();
        if (folder == null) {
            return;
        }
        try {
            if (folderOpener.open(folder)) {
                view.getStatusLabel().setText("Carpeta abierta: " + folder);
            } else {
                view.getStatusLabel().setText("No se puede abrir la carpeta automáticamente en este sistema: " + folder);
            }
        } catch (IOException ex) {
            view.getStatusLabel().setText("No se pudo abrir la carpeta: " + ex.getMessage());
        }
    }

    private <T> void runBackground(String threadName, Callable<T> work,
                                   Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(event -> onSuccess.accept(task.getValue()));
        task.setOnFailed(event -> onFailure.accept(task.getException()));
        new Thread(task, threadName).start();
    }

    private static String rootMessage(Throwable throwable) {
        if (throwable == null) {
            return "error desconocido";
        }
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return (message == null || message.isBlank()) ? current.getClass().getSimpleName() : message;
    }
}
