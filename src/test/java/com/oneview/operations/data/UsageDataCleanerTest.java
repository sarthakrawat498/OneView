package com.oneview.operations.data;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UsageDataCleanerTest {
    private final UsageDataCleaner cleaner = new UsageDataCleaner();

    @Test
    void removesOnlyExactDuplicates() {
        RawUsageRecord original = record("payments-api", 100, 2, 180, "10.00");
        RawUsageRecord changed = record("payments-api", 101, 2, 180, "10.00");

        CleanUsageData result = cleaner.clean(List.of(original, original, changed));

        assertThat(result.records()).hasSize(2);
        assertThat(result.issues())
                .extracting(DataQualityIssue::code)
                .containsExactly(IssueCode.EXACT_DUPLICATE);
    }

    @Test
    void quarantinesNonCanonicalServiceWithoutGuessingItsIdentity() {
        RawUsageRecord canonical = record("payments-api", 95_398, 445, 183, "96.98");
        RawUsageRecord ambiguous = record("Payments-API", 588_035, 737, 46, "147.03");

        CleanUsageData result = cleaner.clean(List.of(canonical, ambiguous));

        assertThat(result.records())
                .extracting(UsageRecord::service)
                .containsExactly("payments-api");
        assertThat(result.issues()).singleElement().satisfies(issue -> {
            assertThat(issue.code()).isEqualTo(IssueCode.NON_CANONICAL_SERVICE);
            assertThat(issue.action()).isEqualTo("QUARANTINED");
        });
    }

    @Test
    void keepsRecordButExcludesOnlyInvalidCost() {
        RawUsageRecord invalidCost = record("search", 1_000, 10, 250, "-12.50");

        CleanUsageData result = cleaner.clean(List.of(invalidCost));

        assertThat(result.records()).singleElement().satisfies(record -> {
            assertThat(record.requests()).isEqualTo(1_000);
            assertThat(record.p95Ms()).isEqualTo(250);
            assertThat(record.costUsd()).isNull();
        });
        assertThat(result.issues())
                .extracting(DataQualityIssue::code)
                .containsExactly(IssueCode.INVALID_COST);
    }

    @Test
    void preservesMissingP95AsUnknownWithoutRejectingRecord() {
        RawUsageRecord missingP95 = record("media-resize", 1_000, 10, null, "12.50");

        CleanUsageData result = cleaner.clean(List.of(missingP95));

        assertThat(result.records()).singleElement().satisfies(record -> assertThat(record.p95Ms()).isNull());
        assertThat(result.issues()).isEmpty();
    }

    private RawUsageRecord record(
            String service, long requests, long errors, Integer p95Ms, String cost
    ) {
        return new RawUsageRecord(
                LocalDate.of(2026, 10, 19), service, "ap-south-1", requests, errors,
                p95Ms, new BigDecimal(cost)
        );
    }
}

