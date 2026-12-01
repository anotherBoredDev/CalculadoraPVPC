package es.iesluisbraille.sostenibilidad;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class EnergyCostCalculator {
    public CalculationResult calculate(List<ConsumptionEntry> consumptions, Map<Instant, BigDecimal> pricesEuroPerKwh) {
        BigDecimal totalConsumption = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (ConsumptionEntry consumption : consumptions) {
            BigDecimal price = pricesEuroPerKwh.get(consumption.timestamp());
            if (price == null) {
                throw new IllegalArgumentException("No hay precio PVPC para el intervalo " + consumption.timestamp() + ".");
            }
            totalConsumption = totalConsumption.add(consumption.kilowattHours());
            totalCost = totalCost.add(consumption.kilowattHours().multiply(price));
        }
        return new CalculationResult(totalConsumption, totalCost);
    }

    public record CalculationResult(BigDecimal totalConsumptionKwh, BigDecimal energyCostEuro) {
    }
}
