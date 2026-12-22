package es.iesluisbraille.sostenibilidad.model;

import java.nio.file.Path;

public record CalculationResult(BillBreakdown bill, Path detailCsvPath, boolean demoMode) {
}
