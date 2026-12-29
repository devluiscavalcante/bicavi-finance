package com.bicavi.report;

import com.bicavi.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@Import(SecurityConfig.class)
class ReportControllerTest {

    private static final Long USER = 7L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService service;

    private static RequestPostProcessor loggedUser() {
        return jwt().jwt(token -> token.subject(String.valueOf(USER)));
    }

    @Test
    void returnsMonthlySummaryOfLoggedUserAsJson() throws Exception {
        when(service.monthlySummary(USER, YearMonth.of(2026, 10))).thenReturn(new MonthlySummaryResponse(
                YearMonth.of(2026, 10),
                new BigDecimal("5000.00"),
                new BigDecimal("470.50"),
                new BigDecimal("350.50"),
                new BigDecimal("120.00"),
                new BigDecimal("4649.50"),
                List.of(new CategoryTotal(1L, "Mercado", new BigDecimal("350.50"))),
                List.of(new CardTotal(4L, "Nubank", new BigDecimal("120.00"), new BigDecimal("120.00"), 3))));

        mockMvc.perform(get("/api/reports/monthly-summary").with(loggedUser()).param("month", "2026-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-10"))
                .andExpect(jsonPath("$.balance").value(4649.50))
                .andExpect(jsonPath("$.totalPaid").value(350.50))
                .andExpect(jsonPath("$.totalToPay").value(120.00))
                .andExpect(jsonPath("$.expensesByCard[0].toPay").value(120.00))
                .andExpect(jsonPath("$.expensesByCategory[0].categoryName").value("Mercado"))
                .andExpect(jsonPath("$.expensesByCard[0].cardName").value("Nubank"))
                .andExpect(jsonPath("$.expensesByCard[0].total").value(120.00))
                .andExpect(jsonPath("$.expensesByCard[0].purchases").value(3));
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/reports/monthly-summary").param("month", "2026-10"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void missingMonthReturns400() throws Exception {
        mockMvc.perform(get("/api/reports/monthly-summary").with(loggedUser()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void returnsMonthlyTrendOfLoggedUserAsJson() throws Exception {
        when(service.monthlyTrend(USER, YearMonth.of(2026, 9), YearMonth.of(2026, 10))).thenReturn(List.of(
                new MonthTrend(YearMonth.of(2026, 9), new BigDecimal("5000.00"), new BigDecimal("5300.00"), new BigDecimal("5300.00"),
                        new BigDecimal("-300.00")),
                new MonthTrend(YearMonth.of(2026, 10), new BigDecimal("0.00"), new BigDecimal("0.00"),
                        new BigDecimal("0.00"), new BigDecimal("0.00"))));

        mockMvc.perform(get("/api/reports/monthly-trend").with(loggedUser())
                        .param("from", "2026-09").param("to", "2026-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].month").value("2026-09"))
                .andExpect(jsonPath("$[0].totalIncome").value(5000.00))
                .andExpect(jsonPath("$[0].totalExpense").value(5300.00))
                .andExpect(jsonPath("$[0].balance").value(-300.00))
                .andExpect(jsonPath("$[1].month").value("2026-10"));
    }

    @Test
    void trendWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/reports/monthly-trend").param("from", "2026-09").param("to", "2026-10"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void trendWithoutToReturns400() throws Exception {
        mockMvc.perform(get("/api/reports/monthly-trend").with(loggedUser()).param("from", "2026-09"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
