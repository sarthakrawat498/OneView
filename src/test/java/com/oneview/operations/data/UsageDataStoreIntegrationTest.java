package com.oneview.operations.data;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class UsageDataStoreIntegrationTest {
    @Test
    void loadsRealDatasetAndReportsKnownQualityIssues() throws Exception {
        ObjectMapper mapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        UsageDataStore store = new UsageDataStore(
                mapper, new UsageDataCleaner(), new ClassPathResource("service-usage.json")
        );

        store.load();

        assertThat(store.data().records()).hasSize(239);
        assertThat(store.data().issues())
                .extracting(DataQualityIssue::code)
                .containsExactlyInAnyOrder(
                        IssueCode.EXACT_DUPLICATE,
                        IssueCode.NON_CANONICAL_SERVICE,
                        IssueCode.INVALID_COST
                );
        assertThat(store.minimumDate()).isEqualTo("2026-10-01");
        assertThat(store.maximumDate()).isEqualTo("2026-10-30");
    }
}

