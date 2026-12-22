package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.infrastructure.CsvBillingPeriodValidator;
import es.iesluisbraille.sostenibilidad.infrastructure.CsvConsumptionReader;
import es.iesluisbraille.sostenibilidad.infrastructure.EsiosClient;
import es.iesluisbraille.sostenibilidad.infrastructure.EsiosTokenProvider;
import es.iesluisbraille.sostenibilidad.infrastructure.HourlyDetailCsvWriter;
import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class BillEstimationService {
    private final CsvConsumptionReader csvReader;
    private final CsvBillingPeriodValidator periodValidator;
    private final DemoPriceProvider demoPriceProvider;
    private final HourlyDetailCsvWriter detailWriter;

    public BillEstimationService() {
        this(new CsvConsumptionReader(), new CsvBillingPeriodValidator(), new DemoPriceProvider(), new HourlyDetailCsvWriter());
    }

    public BillEstimationService(CsvConsumptionReader csvReader,
                                 CsvBillingPeriodValidator periodValidator,
                                 DemoPriceProvider demoPriceProvider,
                                 HourlyDetailCsvWriter detailWriter) {
        this.csvReader = csvReader;
        this.periodValidator = periodValidator;
        this.demoPriceProvider = demoPriceProvider;
        this.detailWriter = detailWriter;
    }

    public CalculationResult calculateBill(Path csvPath, BigDecimal powerP1, BigDecimal powerP2,
                                           boolean meterRented, BigDecimal meterRentalDaily,
                                           LocalDate invoiceDate, boolean demoMode) throws IOException, InterruptedException {
        List<ConsumptionEntry> consumptions = csvReader.read(csvPath);
        BillingPeriod period = periodValidator.validate(consumptions);
        Map<java.time.Instant, BigDecimal> prices = demoMode
                ? demoPriceProvider.pricesFor(period)
                : new EsiosClient(EsiosTokenProvider.loadToken()).fetchPricesEuroPerKwh(period);

        BillBreakdown bill = new BillCalculator(new OfficialRatesProvider()).calculate(period, consumptions, prices,
                powerP1, powerP2, invoiceDate, meterRented ? meterRentalDaily : null);
        Path detailPath = detailWriter.writeNextToInput(csvPath, bill);
        return new CalculationResult(bill, detailPath, demoMode);
    }

    public EsiosClient.HourlyPrice fetchLatestAvailablePrice() throws IOException, InterruptedException {
        return new EsiosClient(EsiosTokenProvider.loadToken()).fetchLatestAvailablePrice();
    }
}
