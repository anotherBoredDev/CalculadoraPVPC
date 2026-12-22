package es.iesluisbraille.sostenibilidad.app;

/** Punto de entrada de compatibilidad que delega en el enrutador de la aplicación. */
public class Main {
    public static void main(String[] args) {
        AppRouter.dispatch(args);
    }
}
