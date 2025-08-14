package com.wsk.SEMS.Service;

import com.wsk.SEMS.Model.Budget;
import com.wsk.SEMS.Repo.BudgetRepo;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class BudgetService {


    private final BudgetRepo budgetRepo;

    public BudgetService(BudgetRepo budgetRepo) {
        this.budgetRepo = budgetRepo;
    }


    @Transactional
    public Budget saveBudget(Budget budget) {

        return budgetRepo.save(budget);
    }
    public List<Budget> getAllBudgets() {
        return budgetRepo.findAll();
    }

    public Budget getBudgetById(int id) {
        return budgetRepo.findById(id).orElseThrow(() -> new RuntimeException("Budget not found"));
    }

    @Transactional
    public Budget updateBudget(int id, Budget budgetDetails) {
        Budget budget = getBudgetById(id);
        String oldDetails = budget.toString();
        budget.setCategory(budgetDetails.getCategory());
        budget.setAmount(budgetDetails.getAmount());
        budget.setCurrency(budgetDetails.getCurrency());
        budget.setStartDate(budgetDetails.getStartDate());
        budget.setEndDate(budgetDetails.getEndDate());
        budget.setThreshold(budgetDetails.getThreshold());
        Budget updatedBudget = budgetRepo.save(budget);


        return updatedBudget;
    }

    @Transactional
    public void deleteBudget(int id) {
        Budget budget = getBudgetById(id);
        budgetRepo.deleteById(id);

    }

    public List<Budget> getBudgetsByCategory(String category) {
        return budgetRepo.findByCategory(category);
    }

    public List<Budget> getActiveBudgets(LocalDate date) {
        return budgetRepo.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date);
    }
}
