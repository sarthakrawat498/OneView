package com.oneview.operations.data;

import java.util.List;

public record CleanUsageData(List<UsageRecord> records, List<DataQualityIssue> issues) {
    public CleanUsageData {
        records = List.copyOf(records);
        issues = List.copyOf(issues);
    }
}

