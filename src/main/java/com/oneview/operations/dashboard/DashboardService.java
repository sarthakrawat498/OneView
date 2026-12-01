package com.oneview.operations.dashboard;

import com.oneview.operations.data.CleanUsageData;
import com.oneview.operations.data.UsageDataCleaner;
import com.oneview.operations.data.UsageDataStore;
import com.oneview.operations.data.UsageRecord;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class DashboardService {
    static final BigDecimal ERROR_RELATIVE_THRESHOLD = new BigDecimal("25");
    static final BigDecimal ERROR_ABSOLUTE_THRESHOLD = new BigDecimal("0.10");
    static final BigDecimal LATENCY_RELATIVE_THRESHOLD = new BigDecimal("20");
    static final BigDecimal LATENCY_ABSOLUTE_THRESHOLD = new BigDecimal("50");
    static final BigDecimal COST_RELATIVE_THRESHOLD = new BigDecimal("20");

    private final UsageDataStore store;

    public DashboardService(UsageDataStore store) {
        this.store = store;
    }

    public ServicesResponse services() {
        return new ServicesResponse(UsageDataCleaner.CANONICAL_SERVICES, store.minimumDate(), store.maximumDate());
    }

    public DashboardResponse dashboard(LocalDate requestedFrom, LocalDate requestedTo, String requestedService) {
        LocalDate from = requestedFrom == null ? store.minimumDate() : requestedFrom;
        LocalDate to = requestedTo == null ? store.maximumDate() : requestedTo;
        validate(from, to, requestedService);

        List<String> selectedServices = requestedService == null || requestedService.isBlank()
                ? UsageDataCleaner.CANONICAL_SERVICES
                : List.of(requestedService);

        Periods periods = periods(from, to);
        CleanUsageData cleanData = store.data();
        List<ServiceCard> cards = selectedServices.stream()
                .map(service -> card(service, cleanData.records(), periods))
                .toList();
        ServiceCard insight = cards.stream()
                .filter(card -> card.status() == TrendStatus.NEEDS_ATTENTION)
                .max(Comparator.comparingInt(card -> card.reasons().size()))
                .orElse(null);

        return new DashboardResponse(
                from, to, requestedService, cards, insight,
                new DashboardResponse.DataQualitySummary(
                        cleanData.records().size(), cleanData.issues().size(), cleanData.issues()
                )
        );
    }

    private void validate(LocalDate from, LocalDate to, String service) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must be on or before 'to'");
        }
        if (from.isBefore(store.minimumDate()) || to.isAfter(store.maximumDate())) {
            throw new IllegalArgumentException("Date range must be within " + store.minimumDate() + " and " + store.maximumDate());
        }
        if (service != null && !service.isBlank() && !UsageDataCleaner.CANONICAL_SERVICES.contains(service)) {
            throw new IllegalArgumentException("Unknown service: " + service);
        }
    }

    private ServiceCard card(String service, List<UsageRecord> all, Periods periods) {
        List<UsageRecord> serviceRecords = all.stream()
                .filter(record -> record.service().equals(service))
                .toList();
        MetricSnapshot current = snapshot(serviceRecords, periods.currentFrom(), periods.currentTo());
        MetricSnapshot baseline = periods.baselineFrom() == null
                ? null
                : snapshot(serviceRecords, periods.baselineFrom(), periods.baselineTo());
        List<StatusReason> reasons = baseline == null ? List.of() : reasons(current, baseline);
        TrendStatus status = classify(current, baseline, reasons);
        return new ServiceCard(
                service, status, periods.currentFrom(), periods.currentTo(), current, baseline, reasons
        );
    }

    MetricSnapshot snapshot(List<UsageRecord> records, LocalDate from, LocalDate to) {
        List<UsageRecord> selected = records.stream()
                .filter(record -> !record.date().isBefore(from) && !record.date().isAfter(to))
                .toList();
        int expectedDays = Math.toIntExact(ChronoUnit.DAYS.between(from, to) + 1);
        int observedDays = Math.toIntExact(selected.stream().map(UsageRecord::date).distinct().count());
        long requests = selected.stream().mapToLong(UsageRecord::requests).sum();
        long errors = selected.stream().mapToLong(UsageRecord::errors).sum();
        BigDecimal errorRate = requests == 0 ? null : percent(BigDecimal.valueOf(errors), BigDecimal.valueOf(requests));
        BigDecimal averageRequests = observedDays == 0 ? null
                : divide(BigDecimal.valueOf(requests), BigDecimal.valueOf(observedDays), 2);

        List<UsageRecord> withLatency = selected.stream().filter(record -> record.p95Ms() != null).toList();
        BigDecimal averageP95 = withLatency.isEmpty() ? null : divide(
                BigDecimal.valueOf(withLatency.stream().mapToLong(UsageRecord::p95Ms).sum()),
                BigDecimal.valueOf(withLatency.size()), 2
        );
        Integer latestP95 = selected.stream()
                .filter(record -> record.p95Ms() != null)
                .max(Comparator.comparing(UsageRecord::date))
                .map(UsageRecord::p95Ms)
                .orElse(null);

        List<BigDecimal> validCosts = selected.stream().map(UsageRecord::costUsd).filter(Objects::nonNull).toList();
        BigDecimal cost = validCosts.isEmpty() ? null
                : validCosts.stream().reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal costPerThousand = cost == null || requests == 0 ? null
                : divide(cost.multiply(BigDecimal.valueOf(1000)), BigDecimal.valueOf(requests), 4);

        return new MetricSnapshot(
                observedDays, expectedDays, requests, averageRequests, errors, errorRate,
                latestP95, averageP95, cost, costPerThousand
        );
    }

    private List<StatusReason> reasons(MetricSnapshot current, MetricSnapshot baseline) {
        List<StatusReason> reasons = new ArrayList<>();
        addReason(reasons, "ERROR_RATE", current.errorRatePct(), baseline.errorRatePct(),
                ERROR_RELATIVE_THRESHOLD, ERROR_ABSOLUTE_THRESHOLD, "percentage points", "error rate");
        addReason(reasons, "P95_LATENCY", current.averageDailyP95Ms(), baseline.averageDailyP95Ms(),
                LATENCY_RELATIVE_THRESHOLD, LATENCY_ABSOLUTE_THRESHOLD, "ms", "reported daily p95");
        addReason(reasons, "COST_EFFICIENCY", current.costPerThousandRequests(), baseline.costPerThousandRequests(),
                COST_RELATIVE_THRESHOLD, BigDecimal.ZERO, "USD / 1K requests", "cost per 1,000 requests");
        return List.copyOf(reasons);
    }

    private void addReason(
            List<StatusReason> target,
            String metric,
            BigDecimal current,
            BigDecimal baseline,
            BigDecimal relativeThreshold,
            BigDecimal absoluteThreshold,
            String unit,
            String label
    ) {
        if (current == null || baseline == null || baseline.signum() == 0) {
            return;
        }
        BigDecimal absolute = current.subtract(baseline);
        BigDecimal relative = percent(absolute, baseline);
        boolean meaningful = relative.abs().compareTo(relativeThreshold) >= 0
                && absolute.abs().compareTo(absoluteThreshold) >= 0;
        if (meaningful) {
            String direction = absolute.signum() > 0 ? "UP" : "DOWN";
            target.add(new StatusReason(
                    metric, direction, current, baseline, relative, absolute, unit,
                    label + " is " + direction.toLowerCase() + " " + relative.abs().setScale(0, RoundingMode.HALF_UP) + "%"
            ));
        }
    }

    private TrendStatus classify(MetricSnapshot current, MetricSnapshot baseline, List<StatusReason> reasons) {
        if (baseline == null || current.observedDays() == 0 || baseline.observedDays() == 0
                || current.observedDays() * 2 < current.expectedDays()
                || baseline.observedDays() * 2 < baseline.expectedDays()) {
            return TrendStatus.INSUFFICIENT_DATA;
        }
        boolean worsening = reasons.stream().anyMatch(reason -> reason.direction().equals("UP"));
        if (worsening) {
            return TrendStatus.NEEDS_ATTENTION;
        }
        boolean improvingReliability = reasons.stream().anyMatch(reason ->
                reason.direction().equals("DOWN")
                        && (reason.metric().equals("ERROR_RATE") || reason.metric().equals("P95_LATENCY"))
        );
        return improvingReliability ? TrendStatus.IMPROVING : TrendStatus.STABLE;
    }

    private Periods periods(LocalDate from, LocalDate to) {
        long totalDays = ChronoUnit.DAYS.between(from, to) + 1;
        if (totalDays < 4) {
            return new Periods(from, to, null, null);
        }
        int windowDays = (int) Math.min(7, totalDays / 2);
        LocalDate currentFrom = to.minusDays(windowDays - 1L);
        LocalDate baselineTo = currentFrom.minusDays(1);
        LocalDate baselineFrom = baselineTo.minusDays(windowDays - 1L);
        return new Periods(currentFrom, to, baselineFrom, baselineTo);
    }

    private static BigDecimal percent(BigDecimal numerator, BigDecimal denominator) {
        return divide(numerator.multiply(BigDecimal.valueOf(100)), denominator, 4);
    }

    private static BigDecimal divide(BigDecimal numerator, BigDecimal denominator, int scale) {
        return numerator.divide(denominator, scale, RoundingMode.HALF_UP);
    }

    private record Periods(LocalDate currentFrom, LocalDate currentTo, LocalDate baselineFrom, LocalDate baselineTo) {
    }
}

