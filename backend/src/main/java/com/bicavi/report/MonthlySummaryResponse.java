package com.bicavi.report;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record MonthlySummaryResponse(
        YearMonth month,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal totalPaid,                   // despesas já pagas
        BigDecimal totalToPay,                  // despesas ainda não pagas (pago + a pagar = totalExpense)
        BigDecimal balance,                     // receitas - despesas pagas (pode ser negativo)
        List<CategoryTotal> expensesByCategory, // do maior gasto para o menor
        List<CardTotal> expensesByCard          // faturas do mês, da maior para a menor
) {
}
