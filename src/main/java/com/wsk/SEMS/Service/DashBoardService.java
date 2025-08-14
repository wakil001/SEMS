package com.wsk.SEMS.Service;

import com.wsk.SEMS.DTO.*;
import com.wsk.SEMS.Model.Budget;
import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Repo.BudgetRepo;
import com.wsk.SEMS.Repo.ExpenditureRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class DashBoardService {
    private static final Logger logger = LoggerFactory.getLogger(DashBoardService.class);

    private final BudgetRepo budgetRepo;
    private final ExpenditureRepo expenditureRepo;
    private final AnalyticService analyticService;

    public DashBoardService(BudgetRepo budgetRepo, ExpenditureRepo expenditureRepo, AnalyticService analyticService) {
        this.budgetRepo = budgetRepo;
        this.expenditureRepo = expenditureRepo;
        this.analyticService = analyticService;
    }

    public DashboardSummary getDashboardSummary(LocalDate date) {
        if (date == null) {
            logger.error("Date parameter is null");
            throw new IllegalArgumentException("Date cannot be null");
        }
        logger.info("Generating dashboard summary for date: {}", date);

        List<Budget> activeBudgets = budgetRepo.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date);
        logger.info("Found {} active budgets", activeBudgets.size());

        Map<String, BudgetStatus> budgetStatus = new HashMap<>();
        for (Budget budget : activeBudgets) {
            if (budget.getCategory() == null) {
                logger.warn("Skipping budget with null category for ID: {}", budget.getId());
                continue;
            }

            BigDecimal allocated = budget.getAmount() != null ? budget.getAmount() : BigDecimal.ZERO;
            String currency = budget.getCurrency() != null ? budget.getCurrency() : "UNKNOWN";

            List<Expenditure> expenditures = expenditureRepo.findByBudgetId(budget.getId());
            if (expenditures == null || expenditures.isEmpty()) {
                logger.info("No expenditures found for budget ID: {}, category: {}", budget.getId(), budget.getCategory());
            }

            BigDecimal spent = expenditures.stream()
                    .filter(exp -> {
                        boolean matches = exp.getAmount() != null && currency.equals(exp.getCurrency());
                        if (!matches) {
                            logger.warn("Expenditure ID: {} skipped due to null amount or currency mismatch (budget: {}, exp: {})",
                                    exp.getId(), currency, exp.getCurrency());
                        }
                        return matches;
                    })
                    .map(Expenditure::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            double percentageUsed = allocated.compareTo(BigDecimal.ZERO) > 0
                    ? spent.divide(allocated, 4, BigDecimal.ROUND_HALF_UP)
                    .multiply(new BigDecimal("100")).doubleValue()
                    : 0.0;

            BigDecimal remaining = allocated.subtract(spent);

            BudgetForecast forecast = analyticService.forecastBudget(budget, date);
            if (forecast == null) {
                logger.warn("Forecast is null for budget ID: {}, using default forecast", budget.getId());
                forecast = new BudgetForecast(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, currency);
            }

            budgetStatus.put(budget.getCategory(), new BudgetStatus(
                    allocated,
                    spent,
                    remaining,
                    percentageUsed,
                    currency,
                    forecast
            ));
        }

        LocalDate startDate = date.minusDays(30);
        List<Expenditure> recentExps = expenditureRepo.findByDateBetween(startDate, date);
        logger.info("Found {} expenditures between {} and {}", recentExps.size(), startDate, date);

        List<ExpenditureSummary> recentExpenditures = recentExps.stream()
                .map(exp -> {
                    if (exp.getSubmittedBy() == null || exp.getAmount() == null || exp.getCurrency() == null) {
                        logger.warn("Skipping expenditure ID: {} due to null fields: submittedBy={}, amount={}, currency={}",
                                exp.getId(), exp.getSubmittedBy(), exp.getAmount(), exp.getCurrency());
                        return null;
                    }
                    return new ExpenditureSummary(
                            exp.getId(),
                            exp.getDescription() != null ? exp.getDescription() : "No description",
                            exp.getAmount(),
                            exp.getCurrency(),
                            exp.getCategory() != null ? exp.getCategory() : "Uncategorized",
                            exp.getDate(),
                            exp.getStatus() != null ? exp.getStatus() : "UNKNOWN",
                            exp.getSubmittedBy().getUsername() != null ? exp.getSubmittedBy().getUsername() : "Unknown"
                    );
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        List<Expenditure> pendingExps = expenditureRepo.findByStatus("PENDING");
        logger.info("Found {} pending expenditures", pendingExps.size());

        List<ExpenditureSummary> pendingExpenditures = pendingExps.stream()
                .map(exp -> {
                    if (exp.getSubmittedBy() == null || exp.getAmount() == null || exp.getCurrency() == null) {
                        logger.warn("Skipping pending expenditure ID: {} due to null fields: submittedBy={}, amount={}, currency={}",
                                exp.getId(), exp.getSubmittedBy(), exp.getAmount(), exp.getCurrency());
                        return null;
                    }
                    return new ExpenditureSummary(
                            exp.getId(),
                            exp.getDescription() != null ? exp.getDescription() : "No description",
                            exp.getAmount(),
                            exp.getCurrency(),
                            exp.getCategory() != null ? exp.getCategory() : "Uncategorized",
                            exp.getDate(),
                            exp.getStatus() != null ? exp.getStatus() : "UNKNOWN",
                            exp.getSubmittedBy().getUsername() != null ? exp.getSubmittedBy().getUsername() : "Unknown"
                    );
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Map<String, List<SpendingTrend>> spendingTrends = analyticService.getSpendingTrends(startDate, date);
        if (spendingTrends == null || spendingTrends.isEmpty()) {
            logger.warn("Spending trends are null or empty for date range {} to {}, using default empty map", startDate, date);
            spendingTrends = new HashMap<>();
        }

        List<Expenditure> approvedExps = expenditureRepo.findByDateBetweenAndStatus(startDate, date, "APPROVED");
        logger.info("Found {} approved expenditures for totalSpent calculation between {} and {} with status APPROVED",
                approvedExps.size(), startDate, date);
        BigDecimal totalSpent = approvedExps.stream()
                .filter(exp -> exp.getAmount() != null)
                .map(Expenditure::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new DashboardSummary(
                budgetStatus,
                recentExpenditures,
                pendingExpenditures,
                spendingTrends,
                activeBudgets.size(),
                totalSpent
        );
    }
}