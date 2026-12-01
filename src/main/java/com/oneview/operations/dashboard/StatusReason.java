package com.oneview.operations.dashboard;

import java.math.BigDecimal;

public record StatusReason(
        String metric,
        String direction,
        BigDecimal current,
        BigDecimal baseline,
        BigDecimal relativeChangePct,
        BigDecimal absoluteChange,
        String unit,
        String message
) {
}

