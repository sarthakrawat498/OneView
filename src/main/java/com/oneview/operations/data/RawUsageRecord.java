package com.oneview.operations.data;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RawUsageRecord(
        LocalDate date,
        String service,
        String region,
        long requests,
        long errors,
        Integer p95Ms,
        BigDecimal costUsd
) {
}

