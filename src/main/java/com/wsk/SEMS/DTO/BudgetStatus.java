package com.wsk.SEMS.DTO;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetStatus {
    private BigDecimal allocated;
    private BigDecimal spent;
    private BigDecimal remaining;
    private double percentageUsed;
    private String currency;
    private BudgetForecast forecast;

    public BudgetStatus(BigDecimal amount, BigDecimal spent, BigDecimal subtract, double percentageUsed, String currency, BudgetForecast budgetForecast) {
    }
}
