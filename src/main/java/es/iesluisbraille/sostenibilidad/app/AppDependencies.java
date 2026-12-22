package es.iesluisbraille.sostenibilidad.app;

import es.iesluisbraille.sostenibilidad.controller.console.ConsoleController;
import es.iesluisbraille.sostenibilidad.controller.gui.GuiController;
import es.iesluisbraille.sostenibilidad.infrastructure.CsvBillingPeriodValidator;
import es.iesluisbraille.sostenibilidad.infrastructure.CsvConsumptionReader;
import es.iesluisbraille.sostenibilidad.infrastructure.DesktopFolderOpener;
import es.iesluisbraille.sostenibilidad.infrastructure.EsiosPriceProvider;
import es.iesluisbraille.sostenibilidad.infrastructure.EsiosTokenProvider;
import es.iesluisbraille.sostenibilidad.infrastructure.HourlyDetailCsvWriter;
import es.iesluisbraille.sostenibilidad.service.BillEstimationService;
import es.iesluisbraille.sostenibilidad.service.DemoPriceProvider;
import es.iesluisbraille.sostenibilidad.service.OfficialRatesProvider;
import es.iesluisbraille.sostenibilidad.view.console.ConsoleView;
import es.iesluisbraille.sostenibilidad.view.gui.PvpcGuiView;

import java.time.Clock;

/** Composición manual de adaptadores y casos de uso en el arranque de la aplicación. */
public final class AppDependencies {
    private AppDependencies() {
    }

    public static BillEstimationService createService() {
        EsiosPriceProvider esios = new EsiosPriceProvider(new EsiosTokenProvider(), Clock.systemUTC());
        return new BillEstimationService(
                new CsvConsumptionReader(),
                new CsvBillingPeriodValidator(),
                new DemoPriceProvider(),
                esios,
                esios,
                new OfficialRatesProvider(),
                new HourlyDetailCsvWriter());
    }

    public static ConsoleController createConsoleController() {
        return new ConsoleController(createService(), new ConsoleView());
    }

    public static GuiController createGuiController(PvpcGuiView view) {
        return new GuiController(view, createService(), new DesktopFolderOpener());
    }
}
