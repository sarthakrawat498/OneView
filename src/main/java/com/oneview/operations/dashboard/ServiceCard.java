package com.oneview.operations.dashboard;

import java.time.LocalDate;
import java.util.List;

public record ServiceCard(
        String service,
        TrendStatus status,
        LocalDate currentFrom,
        LocalDate currentTo,
        MetricSnapshot current,
        MetricSnapshot baseline,
        List<StatusReason> reasons
) {
}

