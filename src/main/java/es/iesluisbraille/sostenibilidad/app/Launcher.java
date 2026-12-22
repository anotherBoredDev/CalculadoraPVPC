package es.iesluisbraille.sostenibilidad.app;

import es.iesluisbraille.sostenibilidad.controller.console.ConsoleController;

public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        if (ConsoleController.shouldLaunchGui(args)) {
            PvpcGuiApp.launchApp(args);
        } else {
            new ConsoleController().run(args);
        }
    }
}
