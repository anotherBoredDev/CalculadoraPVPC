package es.iesluisbraille.sostenibilidad.app;

public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        AppRouter.dispatch(args);
    }
}
