package es.iesluisbraille.sostenibilidad.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppRouterTest {
    @Test
    void launchesGuiOnlyWithoutArguments() {
        assertTrue(AppRouter.shouldLaunchGui(null));
        assertTrue(AppRouter.shouldLaunchGui(new String[0]));
        assertFalse(AppRouter.shouldLaunchGui(new String[]{"--consola"}));
        assertFalse(AppRouter.shouldLaunchGui(new String[]{"--demo"}));
    }
}
