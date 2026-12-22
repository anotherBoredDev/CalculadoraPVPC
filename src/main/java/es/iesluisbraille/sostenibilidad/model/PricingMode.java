package es.iesluisbraille.sostenibilidad.model;

/** Modo de precios usado para estimar un periodo facturado. */
public enum PricingMode {
    REAL_ESIOS,
    DEMO_FICTICIO;

    public boolean isDemo() {
        return this == DEMO_FICTICIO;
    }
}
