package com.oneview.operations.dashboard;

import java.time.LocalDate;
import java.util.List;

public record ServicesResponse(List<String> services, LocalDate minimumDate, LocalDate maximumDate) {
}

