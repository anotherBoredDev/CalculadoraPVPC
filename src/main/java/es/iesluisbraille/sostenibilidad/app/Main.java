package es.iesluisbraille.sostenibilidad.app;

import es.iesluisbraille.sostenibilidad.controller.console.ConsoleController;

/** Compatibility entry point that delegates to the current launcher. */
public class Main {
    public static void main(String[] args) {
        if (ConsoleController.shouldLaunchGui(args)) {
            PvpcGuiApp.launchApp(args);
        } else {
            new ConsoleController().run(args);
        }
    }
}
