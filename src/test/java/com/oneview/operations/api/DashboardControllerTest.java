package com.oneview.operations.api;

import com.oneview.operations.dashboard.DashboardResponse;
import com.oneview.operations.dashboard.DashboardService;
import com.oneview.operations.dashboard.ServicesResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DashboardControllerTest {
    @Test
    void exposesServiceMetadata() throws Exception {
        DashboardService dashboardService = mock(DashboardService.class);
        when(dashboardService.services()).thenReturn(new ServicesResponse(
                List.of("auth-api", "search"),
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 30)
        ));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new DashboardController(dashboardService)).build();

        mvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.services[1]").value("search"))
                .andExpect(jsonPath("$.minimumDate").value("2026-10-01"));
    }

    @Test
    void mapsDashboardFiltersToBackendSelection() throws Exception {
        DashboardService dashboardService = mock(DashboardService.class);
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 30);
        when(dashboardService.dashboard(from, to, "search")).thenReturn(
                new DashboardResponse(from, to, "search", List.of(), null,
                        new DashboardResponse.DataQualitySummary(239, 3, List.of()))
        );
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new DashboardController(dashboardService)).build();

        mvc.perform(get("/api/v1/dashboard")
                        .param("from", "2026-10-01")
                        .param("to", "2026-10-30")
                        .param("service", "search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("search"))
                .andExpect(jsonPath("$.dataQuality.acceptedRecords").value(239));
    }
}
