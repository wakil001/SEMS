package com.wsk.SEMS.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ExpenditureSummary {
    private Integer id;
    private String description;
    private BigDecimal amount;
    private String currency;
    private String category;
    private LocalDate date;
    private String status;
    private String submittedBy;

    public ExpenditureSummary(int id, String description, BigDecimal amount, String currency, String category, LocalDate date, String status, String username) {
    }
}
