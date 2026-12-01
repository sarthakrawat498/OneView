package com.oneview.operations.dashboard;

import com.oneview.operations.data.DataQualityIssue;

import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        LocalDate from,
        LocalDate to,
        String service,
        List<ServiceCard> services,
        ServiceCard primaryInsight,
        DataQualitySummary dataQuality
) {
    public record DataQualitySummary(
            int acceptedRecords,
            int issueCount,
            List<DataQualityIssue> issues
    ) {
    }
}

