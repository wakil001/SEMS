package com.wsk.SEMS.Service;

import com.wsk.SEMS.DTO.BudgetForecast;
import com.wsk.SEMS.DTO.SpendingTrend;
import com.wsk.SEMS.Model.Budget;
import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Repo.ExpenditureRepo;
import jdk.jfr.Category;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AnalyticService {

    private final ExpenditureRepo expenditureRepo;

    public AnalyticService(ExpenditureRepo expenditureRepo) {
        this.expenditureRepo = expenditureRepo;
    }

    public Map<String, List<SpendingTrend>> getSpendingTrends(LocalDate startDate, LocalDate endDate) {

        if(startDate == null || endDate == null) {
            throw new IllegalArgumentException("start and end dates cannot be null");
        }
        if(startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("start date must be before or equal to end date");
        }
        List<Expenditure>  expenditures = expenditureRepo.findByDateBetweenAndStatus(startDate,endDate,"APPROVED");
        if(expenditures.isEmpty()) {
            return new HashMap<>();
        }
        Map<String,Map<String,BigDecimal>> monthlySpending = new HashMap<>();
        Map<String,String> categoryCurrencies = new HashMap<>();
        for(Expenditure exp : expenditures) {
            String category = exp.getCategory();
            String monthKey = exp.getDate().getYear() + "-" + String.format("%02d",exp.getDate().getMonthValue());
            monthlySpending.computeIfAbsent(category,k -> new HashMap<>());
            monthlySpending.get(category).merge(monthKey, exp.getAmount(),BigDecimal::add);
            categoryCurrencies.putIfAbsent(category,exp.getCurrency());
        }

        Map<String,List<SpendingTrend>> trends = new HashMap<>();
        for(String category : monthlySpending.keySet()) {
            List<SpendingTrend> categoryTrends = new ArrayList<>();
            for(Map.Entry<String,BigDecimal> entry : monthlySpending.get(category).entrySet()) {

                categoryTrends.add(new SpendingTrend(
                        entry.getKey(),
                        entry.getValue(),
                        categoryCurrencies.getOrDefault(category,"NGN")
                ));
            }
            trends.put(category,categoryTrends);
        }
        return trends;
    }


    public BudgetForecast forecastBudget (Budget budget, LocalDate currentDate){
        if(budget == null || currentDate == null) {
            throw new IllegalArgumentException("Budget and current date cannot be null");
        }
        if(budget.getStartDate() == null || budget.getEndDate() == null || budget.getAmount() == null ||
        budget.getCurrency() == null) {
            throw new IllegalArgumentException("Budget details cannot be null");
        }

        LocalDate startDate = budget.getStartDate().isAfter(currentDate) ? currentDate : budget.getStartDate();
        List<Expenditure> expenditures = expenditureRepo.findByBudgetIdAndStatusAndDateBefore(
                budget.getId(),"APPROVED", currentDate.plusDays(1)
        );


        BigDecimal totalSpent = expenditures.stream().map(Expenditure::getAmount)
                .reduce(BigDecimal.ZERO,BigDecimal::add);

        long daysPassed = ChronoUnit.DAYS.between(startDate,currentDate) + 1;
        BigDecimal avgDailySpend = daysPassed > 0 ? totalSpent.divide(new BigDecimal(daysPassed),4,BigDecimal.ROUND_HALF_UP)
                : BigDecimal.ZERO;

        long remainingDays = ChronoUnit.DAYS.between(currentDate,budget.getEndDate());
        BigDecimal projectedSpend = avgDailySpend.multiply(new BigDecimal(Math.max(0,remainingDays)));
        BigDecimal projectedTotal = totalSpent.add(projectedSpend);

       BudgetForecast forecast = new BudgetForecast(
               avgDailySpend,
               projectedSpend,
               projectedTotal,
               projectedTotal.compareTo(budget.getAmount()) > 0,
               budget.getCurrency()
       );
        return forecast;

    }
}