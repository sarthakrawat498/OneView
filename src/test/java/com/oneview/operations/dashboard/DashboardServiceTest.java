package com.oneview.operations.dashboard;

import com.oneview.operations.data.CleanUsageData;
import com.oneview.operations.data.UsageDataStore;
import com.oneview.operations.data.UsageRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DashboardServiceTest {
    private final DashboardService service = new DashboardService(mock(UsageDataStore.class));

    @Test
    void calculatesWeightedErrorRateInsteadOfAveragingDailyRates() {
        List<UsageRecord> records = List.of(
                record(LocalDate.of(2026, 10, 1), 100, 10, 100, "10.00"),
                record(LocalDate.of(2026, 10, 2), 900, 0, 200, "90.00")
        );

        MetricSnapshot snapshot = service.snapshot(
                records, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2)
        );

        assertThat(snapshot.errorRatePct()).isEqualByComparingTo("1.0000");
        assertThat(snapshot.averageDailyP95Ms()).isEqualByComparingTo("150.00");
        assertThat(snapshot.costPerThousandRequests()).isEqualByComparingTo("100.0000");
    }

    @Test
    void reportsCoverageAndDoesNotTurnMissingLatencyIntoZero() {
        List<UsageRecord> records = List.of(
                record(LocalDate.of(2026, 10, 1), 100, 1, null, "10.00"),
                record(LocalDate.of(2026, 10, 3), 100, 1, 300, "10.00")
        );

        MetricSnapshot snapshot = service.snapshot(
                records, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 3)
        );

        assertThat(snapshot.observedDays()).isEqualTo(2);
        assertThat(snapshot.expectedDays()).isEqualTo(3);
        assertThat(snapshot.averageDailyP95Ms()).isEqualByComparingTo("300.00");
        assertThat(snapshot.latestP95Ms()).isEqualTo(300);
    }

    private UsageRecord record(LocalDate date, long requests, long errors, Integer p95, String cost) {
        return new UsageRecord(
                date, "search", "ap-southeast-1", requests, errors, p95, new BigDecimal(cost)
        );
    }
}

