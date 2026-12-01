package com.oneview.operations.data;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;

@Component
public class UsageDataCleaner {
    public static final List<String> CANONICAL_SERVICES = List.of(
            "auth-api", "payments-api", "search", "notifications",
            "reports", "media-resize", "web-gateway", "ledger"
    );

    private static final Set<String> CANONICAL_SERVICE_SET = Set.copyOf(CANONICAL_SERVICES);

    public CleanUsageData clean(List<RawUsageRecord> rawRecords) {
        List<UsageRecord> accepted = new ArrayList<>();
        List<DataQualityIssue> issues = new ArrayList<>();
        Set<RawUsageRecord> seen = new HashSet<>();

        for (RawUsageRecord raw : rawRecords) {
            if (!seen.add(raw)) {
                issues.add(new DataQualityIssue(
                        IssueCode.EXACT_DUPLICATE, raw.date(), raw.service(), null,
                        "EXCLUDED", "Exact duplicate record excluded"
                ));
                continue;
            }

            if (raw.date() == null || raw.service() == null || raw.region() == null
                    || raw.requests() <= 0 || raw.errors() < 0 || raw.errors() > raw.requests()) {
                issues.add(new DataQualityIssue(
                        IssueCode.INVALID_RECORD, raw.date(), raw.service(), null,
                        "QUARANTINED", "Record failed required-field or count validation"
                ));
                continue;
            }

            if (!CANONICAL_SERVICE_SET.contains(raw.service())) {
                issues.add(new DataQualityIssue(
                        IssueCode.NON_CANONICAL_SERVICE, raw.date(), raw.service(), "service",
                        "QUARANTINED", "Service identifier is not an exact canonical match"
                ));
                continue;
            }

            Integer p95 = raw.p95Ms();
            if (p95 != null && p95 < 0) {
                issues.add(new DataQualityIssue(
                        IssueCode.INVALID_P95, raw.date(), raw.service(), "p95_ms",
                        "FIELD_EXCLUDED", "Negative p95 excluded from latency calculations"
                ));
                p95 = null;
            }

            BigDecimal cost = raw.costUsd();
            if (cost != null && cost.signum() < 0) {
                issues.add(new DataQualityIssue(
                        IssueCode.INVALID_COST, raw.date(), raw.service(), "cost_usd",
                        "FIELD_EXCLUDED", "Negative cost excluded from cost calculations"
                ));
                cost = null;
            }

            accepted.add(new UsageRecord(
                    raw.date(), raw.service(), raw.region(), raw.requests(), raw.errors(), p95, cost
            ));
        }

        return new CleanUsageData(accepted, issues);
    }
}

