package es.iesluisbraille.sostenibilidad.model;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

/** Datos introducidos por el usuario para estimar la factura de un CSV. */
public record BillCalculationRequest(
        Path csvPath,
        BigDecimal powerP1Kw,
        BigDecimal powerP2Kw,
        boolean meterRented,
        BigDecimal meterRentalDailyEuro,
        LocalDate issueDate,
        PricingMode pricingMode) {
}
