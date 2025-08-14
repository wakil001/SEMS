package com.wsk.SEMS.Repo;

import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenditureRepo extends JpaRepository<Expenditure,Integer> {
    @Query("SELECT e FROM Expenditure e WHERE LOWER(e.category) = LOWER(:category)")
    List<Expenditure> findByCategory(String category);

    List<Expenditure> findByDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("SELECT e.category, SUM(e.amount) FROM Expenditure e WHERE e.status = 'APPROVED' GROUP BY e.category")
    List<Object[]> getCategoryApprovedExpenditure();

    @Query("SELECT e FROM Expenditure e WHERE e.budget.id = :budgetId")
    List<Expenditure> findByBudgetId(@Param("budgetId") int budgetId);


    List<Expenditure> findByStatus(String status);

    List<Expenditure> findBySubmittedBy(User user);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expenditure e WHERE e.budget.id = :budgetId")
    BigDecimal getTotalSpentByBudgetId(@Param("budgetId") Integer budgetId);

    List<Expenditure> findByDateBetweenAndStatus(LocalDate startDate, LocalDate endDate, String approved);

    List<Expenditure> findByBudgetIdAndStatusAndDateBefore(int id, String approved, LocalDate localDate);

}
