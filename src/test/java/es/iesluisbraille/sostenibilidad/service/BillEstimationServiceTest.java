package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.infrastructure.CsvBillingPeriodValidator;
import es.iesluisbraille.sostenibilidad.model.BillBreakdown;
import es.iesluisbraille.sostenibilidad.model.BillCalculationRequest;
import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.CalculationResult;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;
import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;
import es.iesluisbraille.sostenibilidad.model.PowerRate;
import es.iesluisbraille.sostenibilidad.model.PricingMode;
import es.iesluisbraille.sostenibilidad.model.TaxRate;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BillEstimationServiceTest {
    private static final Instant START = Instant.parse("2026-05-31T10:00:00Z");
    private static final BillingPeriod PERIOD = new BillingPeriod(START, START.plusSeconds(3600));
    private static final Path CSV = Path.of("consumo.csv");
    private static final Path DETAIL = Path.of("consumo-detalle.csv");

    @Test
    void usesDemoPricesWithoutConsultingRealProvider() throws Exception {
        FakePriceProvider demo = new FakePriceProvider();
        FakePriceProvider real = new FakePriceProvider();
        BillEstimationService service = service(demo, real);
        BillCalculationRequest request = request(PricingMode.DEMO_FICTICIO);

        CalculationResult result = service.calculateBill(request);

        assertEquals(1, demo.calls.get());
        assertEquals(0, real.calls.get());
        assertEquals(PricingMode.DEMO_FICTICIO, result.pricingMode());
        assertEquals(DETAIL, result.detailCsvPath());
        assertEquals(new BigDecimal("127.18"), result.bill().totalEuro());
    }

    @Test
    void usesRealPricesForRealMode() throws Exception {
        FakePriceProvider demo = new FakePriceProvider();
        FakePriceProvider real = new FakePriceProvider();
        BillEstimationService service = service(demo, real);

        CalculationResult result = service.calculateBill(request(PricingMode.REAL_ESIOS));

        assertEquals(0, demo.calls.get());
        assertEquals(1, real.calls.get());
        assertEquals(PricingMode.REAL_ESIOS, result.pricingMode());
    }

    @Test
    void delegatesLatestPublishedPriceLookup() throws Exception {
        LatestPublishedPrice latest = new LatestPublishedPrice(START, new BigDecimal("0.22351"));
        BillEstimationService service = service(new FakePriceProvider(), new FakePriceProvider(), latest);

        assertEquals(latest, service.fetchLatestAvailablePrice());
    }

    private BillEstimationService service(PvpcPriceProvider demo, PvpcPriceProvider real) {
        return service(demo, real, new LatestPublishedPrice(START, BigDecimal.ONE));
    }

    private BillEstimationService service(PvpcPriceProvider demo, PvpcPriceProvider real, LatestPublishedPrice latest) {
        return new BillEstimationService(
                new FakeConsumptionReader(),
                new CsvBillingPeriodValidator(),
                demo,
                real,
                () -> latest,
                new FakeRatesProvider(),
                new FakeDetailWriter());
    }

    private BillCalculationRequest request(PricingMode pricingMode) {
        return new BillCalculationRequest(CSV, BigDecimal.ZERO, BigDecimal.ZERO,
                false, null, LocalDate.of(2026, 6, 1), pricingMode);
    }

    private static final class FakeConsumptionReader implements ConsumptionReader {
        @Override
        public List<ConsumptionEntry> read(Path path) {
            assertEquals(CSV, path);
            return List.of(new ConsumptionEntry(START, new BigDecimal("100")));
        }
    }

    private static final class FakePriceProvider implements PvpcPriceProvider {
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public Map<Instant, BigDecimal> pricesFor(BillingPeriod period) {
            calls.incrementAndGet();
            assertEquals(PERIOD, period);
            return Map.of(START, BigDecimal.ONE);
        }
    }

    private static final class FakeRatesProvider implements RatesProvider {
        @Override
        public PowerRate powerRateFor(LocalDate date) {
            return new PowerRate(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31),
                    BigDecimal.ZERO, BigDecimal.ZERO);
        }

        @Override
        public TaxRate taxRateFor(LocalDate issueDate) {
            return new TaxRate(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31),
                    new BigDecimal("0.0511269632"), new BigDecimal("0.21"), BigDecimal.ZERO);
        }
    }

    private static final class FakeDetailWriter implements HourlyDetailWriter {
        @Override
        public Path writeNextToInput(Path inputCsv, BillBreakdown breakdown) throws IOException {
            assertEquals(CSV, inputCsv);
            assertEquals(PERIOD, breakdown.period());
            return DETAIL;
        }
    }
}
