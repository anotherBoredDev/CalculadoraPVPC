package es.iesluisbraille.sostenibilidad.app;

import es.iesluisbraille.sostenibilidad.controller.gui.GuiController;
import es.iesluisbraille.sostenibilidad.view.gui.PvpcGuiView;
import javafx.application.Application;
import javafx.stage.Stage;

public class PvpcGuiApp extends Application {

    public static void launchApp(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        PvpcGuiView view = new PvpcGuiView();
        GuiController controller = new GuiController(view);
        view.show(stage);
        controller.initialize(stage);
    }
}
