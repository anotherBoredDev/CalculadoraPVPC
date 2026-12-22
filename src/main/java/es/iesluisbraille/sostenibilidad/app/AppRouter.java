package es.iesluisbraille.sostenibilidad.app;

/** Enrutamiento entre la interfaz gráfica (sin argumentos) y la consola. */
public final class AppRouter {
    private AppRouter() {
    }

    public static boolean shouldLaunchGui(String[] args) {
        return args == null || args.length == 0;
    }

    public static void dispatch(String[] args) {
        if (shouldLaunchGui(args)) {
            PvpcGuiApp.launchApp(args);
        } else {
            AppDependencies.createConsoleController().run(args);
        }
    }
}
