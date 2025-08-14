package com.wsk.SEMS.Request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class createExpenditureRequest {
    private String description;
    private BigDecimal amount;
    private String currency;
    private LocalDate date;
    private String category;
}
