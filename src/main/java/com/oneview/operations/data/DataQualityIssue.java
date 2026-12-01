package com.oneview.operations.data;

import java.time.LocalDate;

public record DataQualityIssue(
        IssueCode code,
        LocalDate date,
        String service,
        String field,
        String action,
        String message
) {
}

