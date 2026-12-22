package es.iesluisbraille.sostenibilidad.view.gui;

import es.iesluisbraille.sostenibilidad.model.PricingMode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.Clock;
import java.time.LocalDate;

public final class PvpcGuiView {
    private static final String REAL_MODE_LABEL = "Real (ESIOS)";
    private static final String DEMO_MODE_LABEL = "Demo (ficticio)";

    private final TextField csvPathField = new TextField();
    private final TextField p1Field = new TextField();
    private final TextField p2Field = new TextField();
    private final CheckBox rentedCheck = new CheckBox("Contador alquilado");
    private final TextField rentalDailyField = new TextField();
    private final TextField issueDateField = new TextField();
    private final ComboBox<String> modeBox = new ComboBox<>();
    private final Label statusLabel = new Label("Selecciona un CSV y completa los datos para calcular la estimación.");
    private final Label latestPriceLabel = new Label("Sin consultar.");
    private final TextArea summaryArea = new TextArea();
    private final Label detailPathLabel = new Label("No se ha generado ningún CSV de detalle todavía.");
    private final Button openFolderButton = new Button("Abrir carpeta");
    private final Button browseButton = new Button("Examinar...");
    private final Button latestButton = new Button("Consultar último precio publicado");
    private final Button calculateButton = new Button("Calcular estimación");
    private final LineChart<String, Number> priceChart = createChart();

    public PvpcGuiView() {
        this(Clock.systemDefaultZone());
    }

    public PvpcGuiView(Clock clock) {
        issueDateField.setText(LocalDate.now(clock).toString());
    }

    public PricingMode getSelectedPricingMode() {
        return DEMO_MODE_LABEL.equals(modeBox.getValue()) ? PricingMode.DEMO_FICTICIO : PricingMode.REAL_ESIOS;
    }

    public void show(Stage stage) {
        stage.setTitle("Estimador factura PVPC 2.0TD (Península)");

        csvPathField.setPromptText("Ruta al CSV de consumo horario");
        p1Field.setPromptText("Ej. 4.6");
        p2Field.setPromptText("Ej. 4.6");
        rentalDailyField.setPromptText("Ej. 0.02663");
        rentalDailyField.setDisable(true);

        modeBox.getItems().addAll(REAL_MODE_LABEL, DEMO_MODE_LABEL);
        modeBox.setValue(REAL_MODE_LABEL);

        summaryArea.setEditable(false);
        summaryArea.setWrapText(true);
        summaryArea.setPrefRowCount(16);
        openFolderButton.setDisable(true);
        calculateButton.setDefaultButton(true);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        int row = 0;
        form.add(new Label("CSV de consumo:"), 0, row);
        HBox csvBox = new HBox(8, csvPathField, browseButton);
        HBox.setHgrow(csvPathField, Priority.ALWAYS);
        form.add(csvBox, 1, row++);

        form.add(new Label("Potencia P1 (kW):"), 0, row);
        form.add(p1Field, 1, row++);
        form.add(new Label("Potencia P2 (kW):"), 0, row);
        form.add(p2Field, 1, row++);
        form.add(rentedCheck, 0, row, 2, 1);
        row++;
        form.add(new Label("Alquiler contador (€/día, antes de impuestos):"), 0, row);
        form.add(rentalDailyField, 1, row++);
        form.add(new Label("Fecha de emisión (AAAA-MM-DD):"), 0, row);
        form.add(issueDateField, 1, row++);
        form.add(new Label("Modo de precios:"), 0, row);
        form.add(modeBox, 1, row++);

        HBox actions = new HBox(10, calculateButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox latestBox = new VBox(6,
                new Label("Último precio PVPC publicado (Península, ESIOS indicador 1001)"),
                new HBox(10, latestButton),
                latestPriceLabel);
        latestBox.setPadding(new Insets(10));
        latestBox.setStyle("-fx-border-color: #d0d7de; -fx-border-radius: 4; -fx-background-radius: 4;");

        Label note = new Label("La estimación excluye descuento/financiación del bono social, autoconsumo, servicios añadidos y ajustes no recurrentes.");
        note.setWrapText(true);

        VBox resultBox = new VBox(10,
                new Label("Precio PVPC horario del periodo"),
                priceChart,
                new Label("Desglose estimado"),
                summaryArea,
                new Label("CSV de detalle horario"),
                detailPathLabel,
                openFolderButton);
        VBox.setVgrow(priceChart, Priority.ALWAYS);
        VBox.setVgrow(summaryArea, Priority.ALWAYS);

        VBox top = new VBox(12,
                latestBox,
                new Separator(),
                new Label("Estimación de factura"),
                form,
                actions,
                statusLabel,
                note,
                new Separator());
        top.setPadding(new Insets(12));

        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(resultBox);
        BorderPane.setMargin(resultBox, new Insets(0, 12, 12, 12));

        stage.setScene(new Scene(root, 1100, 820));
        stage.show();
    }

    private LineChart<String, Number> createChart() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Hora / intervalo");
        xAxis.setTickLabelRotation(45);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Precio PVPC (€/kWh)");
        yAxis.setForceZeroInRange(false);
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setPrefHeight(320);
        return chart;
    }

    public TextField getCsvPathField() { return csvPathField; }
    public TextField getP1Field() { return p1Field; }
    public TextField getP2Field() { return p2Field; }
    public CheckBox getRentedCheck() { return rentedCheck; }
    public TextField getRentalDailyField() { return rentalDailyField; }
    public TextField getIssueDateField() { return issueDateField; }
    public ComboBox<String> getModeBox() { return modeBox; }
    public Label getStatusLabel() { return statusLabel; }
    public Label getLatestPriceLabel() { return latestPriceLabel; }
    public TextArea getSummaryArea() { return summaryArea; }
    public Label getDetailPathLabel() { return detailPathLabel; }
    public Button getOpenFolderButton() { return openFolderButton; }
    public Button getBrowseButton() { return browseButton; }
    public Button getLatestButton() { return latestButton; }
    public Button getCalculateButton() { return calculateButton; }
    public LineChart<String, Number> getPriceChart() { return priceChart; }
}
