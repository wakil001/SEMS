package com.wsk.SEMS.DTO;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SpendingTrend {

    private String month;
    private BigDecimal amount;
    private String currency;

    public SpendingTrend(String key, BigDecimal value, String ngn) {
    }
}
