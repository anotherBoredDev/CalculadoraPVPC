package es.iesluisbraille.sostenibilidad.controller.gui;

import es.iesluisbraille.sostenibilidad.controller.console.ConsoleController;
import es.iesluisbraille.sostenibilidad.infrastructure.EsiosClient;
import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.service.BillEstimationService;
import es.iesluisbraille.sostenibilidad.view.console.ConsoleView;
import es.iesluisbraille.sostenibilidad.view.gui.PvpcGuiView;
import javafx.concurrent.Task;
import javafx.scene.chart.XYChart;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class GuiController {
    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final PvpcGuiView view;
    private final BillEstimationService estimationService;
    private Path lastDetailPath;

    public GuiController(PvpcGuiView view) {
        this(view, new BillEstimationService());
    }

    public GuiController(PvpcGuiView view, BillEstimationService estimationService) {
        this.view = view;
        this.estimationService = estimationService;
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
        Task<EsiosClient.HourlyPrice> task = new Task<>() {
            @Override
            protected EsiosClient.HourlyPrice call() throws Exception {
                return estimationService.fetchLatestAvailablePrice();
            }
        };
        task.setOnSucceeded(event -> {
            EsiosClient.HourlyPrice latest = task.getValue();
            view.getLatestPriceLabel().setText("Hora de inicio: " + latest.timestamp().atZone(es.iesluisbraille.sostenibilidad.model.BillingPeriod.ZONE)
                    + " | Precio: " + latest.euroPerKwh().setScale(5, RoundingMode.HALF_UP).toPlainString() + " €/kWh"
                    + " | Último intervalo publicado (no tiempo real).");
            view.getStatusLabel().setText("Último precio publicado consultado correctamente.");
            view.getLatestButton().setDisable(false);
        });
        task.setOnFailed(event -> {
            view.getStatusLabel().setText("No se pudo consultar el precio actual: " + rootMessage(task.getException()));
            view.getLatestPriceLabel().setText("Consulta fallida.");
            view.getLatestButton().setDisable(false);
        });
        new Thread(task, "pvpc-latest-price").start();
    }

    private void calculate() {
        final Path csvPath;
        final BigDecimal p1;
        final BigDecimal p2;
        final boolean rented;
        final BigDecimal rentalDaily;
        final LocalDate issueDate;
        final boolean demoMode;
        try {
            String csvText = view.getCsvPathField().getText().trim();
            if (csvText.isEmpty()) {
                throw new IllegalArgumentException("Selecciona un fichero CSV de consumo.");
            }
            csvPath = Path.of(csvText).toAbsolutePath().normalize();
            p1 = ConsoleController.readPower(view.getP1Field().getText(), "P1");
            p2 = ConsoleController.readPower(view.getP2Field().getText(), "P2");
            rented = view.getRentedCheck().isSelected();
            rentalDaily = rented ? ConsoleController.readNonNegativeDecimal(view.getRentalDailyField().getText(), "alquiler diario antes de impuestos") : null;
            issueDate = ConsoleController.readInvoiceDate(view.getIssueDateField().getText());
            demoMode = "Demo (ficticio)".equals(view.getModeBox().getValue());
        } catch (IllegalArgumentException ex) {
            view.getStatusLabel().setText("Revisa los datos: " + ex.getMessage());
            return;
        }

        view.getCalculateButton().setDisable(true);
        view.getStatusLabel().setText(demoMode ? "Calculando estimación con precios demo..." : "Consultando ESIOS y calculando estimación...");
        Task<CalculationResult> task = new Task<>() {
            @Override
            protected CalculationResult call() throws Exception {
                return estimationService.calculateBill(csvPath, p1, p2, rented, rentalDaily, issueDate, demoMode);
            }
        };
        task.setOnSucceeded(event -> {
            CalculationResult result = task.getValue();
            showResult(result, p1, p2, rented);
            view.getStatusLabel().setText("Estimación calculada correctamente.");
            view.getCalculateButton().setDisable(false);
        });
        task.setOnFailed(event -> {
            view.getStatusLabel().setText("No se pudo completar el cálculo: " + rootMessage(task.getException()));
            view.getCalculateButton().setDisable(false);
        });
        new Thread(task, "pvpc-calculate").start();
    }

    private void showResult(CalculationResult result, BigDecimal p1, BigDecimal p2, boolean rented) {
        BillBreakdown bill = result.bill();
        view.getSummaryArea().setText(ConsoleView.formatBill(bill, p1, p2, rented, result.detailCsvPath(), result.demoMode()));
        view.getDetailPathLabel().setText(result.detailCsvPath().toString());
        lastDetailPath = result.detailCsvPath();
        view.getOpenFolderButton().setDisable(false);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(result.demoMode() ? "PVPC demo (ficticio) €/kWh" : "PVPC real €/kWh");
        int index = 0;
        for (BillBreakdown.HourlyLine line : bill.hourlyLines()) {
            String label = line.timestamp().atZone(es.iesluisbraille.sostenibilidad.model.BillingPeriod.ZONE).format(HOUR_FORMAT);
            if (bill.hourlyLines().size() > 120 && index % 6 != 0 && index != bill.hourlyLines().size() - 1) {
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
        try {
            Path folder = lastDetailPath.getParent();
            if (folder == null) {
                return;
            }
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder.toFile());
                view.getStatusLabel().setText("Carpeta abierta: " + folder);
            } else {
                view.getStatusLabel().setText("No se puede abrir la carpeta automáticamente en este sistema: " + folder);
            }
        } catch (IOException ex) {
            view.getStatusLabel().setText("No se pudo abrir la carpeta: " + ex.getMessage());
        }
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
