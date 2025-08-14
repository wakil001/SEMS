package com.wsk.SEMS.DTO;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(force = true)
public class DashboardSummary {
    private final Map<String,BudgetStatus> budgetStatus;
    private final List<ExpenditureSummary> recentExpenditures;
    private final List<ExpenditureSummary> pendingExpenditures;
    private final Map<String,List<SpendingTrend>> spendingTrends;
    private final int totalBudgets;
    private final BigDecimal totalSpent;

}
