package com.wsk.SEMS.Repo;

import com.wsk.SEMS.Model.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BudgetRepo extends JpaRepository<Budget,Integer> {

    List<Budget> findByCategory(String category);

    List<Budget> findByStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate startDate,LocalDate endDate);
}
