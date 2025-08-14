package com.wsk.SEMS.Controller;


import com.wsk.SEMS.Model.Budget;
import com.wsk.SEMS.Service.BudgetService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/budget")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }


    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public Budget createBudget(@RequestBody Budget budget) {
        return budgetService.saveBudget(budget);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public List<Budget> getAllBudgets() {
        return budgetService.getAllBudgets();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public Budget getBudgetById(@PathVariable int id) {
        return budgetService.getBudgetById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Budget updateBudget(@PathVariable int id, @RequestBody Budget budget) {
        return budgetService.updateBudget(id, budget);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteBudget(@PathVariable int id) {
        budgetService.deleteBudget(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/category/{category}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public List<Budget> getBudgetsByCategory(@PathVariable String category) {
        return budgetService.getBudgetsByCategory(category);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public List<Budget> getActiveBudgets(@RequestParam String date) {
        return budgetService.getActiveBudgets(LocalDate.parse(date));
    }
}
