package com.wsk.SEMS.DTO;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetForecast {

    private BigDecimal averageDailySpend;
    private BigDecimal projectedSpend;
    private BigDecimal projectedTotal;
    private boolean willExceed;
    private String currency;

    public BudgetForecast(BigDecimal avgDailySpend, BigDecimal projectedSpend, BigDecimal projectedTotal, boolean b, String currency) {
    }
}
