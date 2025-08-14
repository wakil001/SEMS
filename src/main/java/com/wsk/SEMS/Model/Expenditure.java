package com.wsk.SEMS.Model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Expenditure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;

    private String description;
    private BigDecimal amount;
    private String currency;
    private LocalDate date;
    private String category;

    @ManyToOne
    @JoinColumn(name = "budget_id")
    private Budget budget;

    @ManyToOne
    @JoinColumn(name="submitted_by")
    private User submittedBy;

    @ManyToOne
    @JoinColumn(name="approved_by")
    private User approvedBy;
    @Column(nullable = false)
    private String status;

    @Lob
    @Column(name="receipt")
    private byte[] receipt;

}
