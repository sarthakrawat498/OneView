package com.oneview.operations.data;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Component
public class UsageDataStore {
    private final ObjectMapper objectMapper;
    private final UsageDataCleaner cleaner;
    private final Resource dataResource;
    private CleanUsageData data;
    private LocalDate minimumDate;
    private LocalDate maximumDate;

    public UsageDataStore(
            ObjectMapper objectMapper,
            UsageDataCleaner cleaner,
            @Value("${oneview.data.location}") Resource dataResource
    ) {
        this.objectMapper = objectMapper;
        this.cleaner = cleaner;
        this.dataResource = dataResource;
    }

    @PostConstruct
    void load() throws IOException {
        try (InputStream input = dataResource.getInputStream()) {
            ObjectMapper dataMapper = objectMapper.rebuild()
                    .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                    .build();
            List<RawUsageRecord> raw = dataMapper.readValue(input, new TypeReference<>() {});
            data = cleaner.clean(raw);
        }
        if (data.records().isEmpty()) {
            throw new IllegalStateException("No valid usage records were loaded");
        }
        minimumDate = data.records().stream().map(UsageRecord::date).min(Comparator.naturalOrder()).orElseThrow();
        maximumDate = data.records().stream().map(UsageRecord::date).max(Comparator.naturalOrder()).orElseThrow();
    }

    public CleanUsageData data() {
        return data;
    }

    public LocalDate minimumDate() {
        return minimumDate;
    }

    public LocalDate maximumDate() {
        return maximumDate;
    }
}

