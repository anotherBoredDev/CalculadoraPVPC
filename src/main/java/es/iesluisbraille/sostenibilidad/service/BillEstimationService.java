package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillCalculationRequest;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Caso de uso compartido por la consola y la GUI para estimar facturas y consultar precios. */
public class BillEstimationService {
    private final ConsumptionReader consumptionReader;
    private final BillingPeriodValidator periodValidator;
    private final PvpcPriceProvider demoPriceProvider;
    private final PvpcPriceProvider realPriceProvider;
    private final LatestPriceProvider latestPriceProvider;
    private final BillCalculator billCalculator;
    private final HourlyDetailWriter detailWriter;

    public BillEstimationService(ConsumptionReader consumptionReader,
                                 BillingPeriodValidator periodValidator,
                                 PvpcPriceProvider demoPriceProvider,
                                 PvpcPriceProvider realPriceProvider,
                                 LatestPriceProvider latestPriceProvider,
                                 RatesProvider ratesProvider,
                                 HourlyDetailWriter detailWriter) {
        this.consumptionReader = Objects.requireNonNull(consumptionReader, "consumptionReader");
        this.periodValidator = Objects.requireNonNull(periodValidator, "periodValidator");
        this.demoPriceProvider = Objects.requireNonNull(demoPriceProvider, "demoPriceProvider");
        this.realPriceProvider = Objects.requireNonNull(realPriceProvider, "realPriceProvider");
        this.latestPriceProvider = Objects.requireNonNull(latestPriceProvider, "latestPriceProvider");
        this.billCalculator = new BillCalculator(Objects.requireNonNull(ratesProvider, "ratesProvider"));
        this.detailWriter = Objects.requireNonNull(detailWriter, "detailWriter");
    }

    public CalculationResult calculateBill(BillCalculationRequest request) throws IOException, InterruptedException {
        List<ConsumptionEntry> consumptions = consumptionReader.read(request.csvPath());
        BillingPeriod period = periodValidator.validate(consumptions);
        PvpcPriceProvider priceProvider = request.pricingMode().isDemo() ? demoPriceProvider : realPriceProvider;
        Map<Instant, BigDecimal> prices = priceProvider.pricesFor(period);

        BillBreakdown bill = billCalculator.calculate(period, consumptions, prices,
                request.powerP1Kw(), request.powerP2Kw(), request.issueDate(),
                request.meterRented() ? request.meterRentalDailyEuro() : null);
        Path detailPath = detailWriter.writeNextToInput(request.csvPath(), bill);
        return new CalculationResult(bill, detailPath, request.pricingMode());
    }

    public LatestPublishedPrice fetchLatestAvailablePrice() throws IOException, InterruptedException {
        return latestPriceProvider.fetchLatestPublishedPrice();
    }
}
