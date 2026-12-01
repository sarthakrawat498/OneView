package com.oneview.operations.dashboard;

import java.math.BigDecimal;

public record MetricSnapshot(
        int observedDays,
        int expectedDays,
        long requests,
        BigDecimal averageRequestsPerDay,
        long errors,
        BigDecimal errorRatePct,
        Integer latestP95Ms,
        BigDecimal averageDailyP95Ms,
        BigDecimal costUsd,
        BigDecimal costPerThousandRequests
) {
}

