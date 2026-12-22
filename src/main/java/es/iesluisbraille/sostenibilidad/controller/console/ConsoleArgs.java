package es.iesluisbraille.sostenibilidad.controller.console;

import es.iesluisbraille.sostenibilidad.model.PricingMode;

import java.util.Arrays;

/** Interpretación de los argumentos de línea de comandos en modo consola. */
public record ConsoleArgs(boolean latestPriceMode, PricingMode pricingMode) {
    private static final String CONSOLE_FLAG = "--consola";
    private static final String DEMO_FLAG = "--demo";
    private static final String ACTUAL_FLAG = "--actual";

    /** Devuelve null cuando los argumentos no son una combinación admitida. */
    public static ConsoleArgs parse(String[] args) {
        if (args == null) {
            return null;
        }
        boolean consoleMode = hasFlag(args, CONSOLE_FLAG);
        boolean demoFlag = hasFlag(args, DEMO_FLAG);
        boolean latestMode = hasFlag(args, ACTUAL_FLAG);
        int known = (consoleMode ? 1 : 0) + (demoFlag ? 1 : 0) + (latestMode ? 1 : 0);
        if (known != args.length || (demoFlag && latestMode)) {
            return null;
        }
        PricingMode pricingMode = demoFlag ? PricingMode.DEMO_FICTICIO : PricingMode.REAL_ESIOS;
        if (consoleMode) {
            return new ConsoleArgs(latestMode, pricingMode);
        }
        if (demoFlag || latestMode) {
            return new ConsoleArgs(latestMode, pricingMode);
        }
        return null;
    }

    private static boolean hasFlag(String[] args, String flag) {
        return Arrays.stream(args).anyMatch(arg -> arg.equalsIgnoreCase(flag));
    }
}
