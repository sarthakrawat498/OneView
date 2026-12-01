package com.oneview.operations.api;

import com.oneview.operations.dashboard.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {
    @Test
    void returnsProblemDetailForInvalidServiceSelection() throws Exception {
        DashboardService service = mock(DashboardService.class);
        when(service.dashboard(any(), any(), eq("unknown")))
                .thenThrow(new IllegalArgumentException("Unknown service: unknown"));
        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new DashboardController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        mvc.perform(get("/api/v1/dashboard").param("service", "unknown"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid dashboard request"))
                .andExpect(jsonPath("$.detail").value("Unknown service: unknown"))
                .andExpect(jsonPath("$.path").value("/api/v1/dashboard"));
    }

    @Test
    void rejectsMalformedIsoDate() throws Exception {
        DashboardService service = mock(DashboardService.class);
        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new DashboardController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        mvc.perform(get("/api/v1/dashboard").param("from", "10-01-2026"))
                .andExpect(status().isBadRequest());
    }
}

