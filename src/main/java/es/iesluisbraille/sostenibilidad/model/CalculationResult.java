package es.iesluisbraille.sostenibilidad.model;

import java.nio.file.Path;
import java.util.Objects;

public record CalculationResult(BillBreakdown bill, Path detailCsvPath, PricingMode pricingMode) {
    public CalculationResult {
        Objects.requireNonNull(bill, "bill");
        Objects.requireNonNull(detailCsvPath, "detailCsvPath");
        Objects.requireNonNull(pricingMode, "pricingMode");
    }
}
