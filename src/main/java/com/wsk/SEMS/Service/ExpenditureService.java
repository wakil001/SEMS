package com.wsk.SEMS.Service;

import com.wsk.SEMS.Exceptions.*;
import com.wsk.SEMS.Model.Budget;
import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Model.User;
import com.wsk.SEMS.Repo.BudgetRepo;
import com.wsk.SEMS.Repo.ExpenditureRepo;
import com.wsk.SEMS.Repo.UserRepo;
import com.wsk.SEMS.Request.createExpenditureRequest;
import jakarta.mail.MessagingException;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.DataSource;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExpenditureService {

    private final ExpenditureRepo expenditureRepo;
    private final BudgetRepo budgetRepo;
    private final UserRepo userRepo;
    private final EmailService emailService;
    private final CurrencyConversionService currencyCoversionService;
    private final Logger logger = LoggerFactory.getLogger(ExpenditureService.class);
    private final DataSource dataSource;

    public ExpenditureService(ExpenditureRepo expenditureRepo, BudgetRepo budgetRepo, UserRepo userRepo, EmailService emailService, CurrencyConversionService currencyCoversionService, DataSource dataSource) {
        this.expenditureRepo = expenditureRepo;
        this.budgetRepo = budgetRepo;
        this.userRepo = userRepo;
        this.emailService = emailService;

        this.currencyCoversionService = currencyCoversionService;
        this.dataSource = dataSource;
    }

    @Transactional
    public Expenditure saveExpenditure(createExpenditureRequest request, MultipartFile receipt) throws IOException, UserNotFoundException, ExceedsBudgetException, MessagingException {

        Budget budget = validateAndGetBudget(request.getCategory(), request.getDate());

        BigDecimal convertedAmount = request.getCategory().equals(budget.getCurrency())
                ? request.getAmount()
                : currencyCoversionService.convert(request.getAmount(), request.getCurrency(), budget.getCurrency());

        BigDecimal spentAmount = expenditureRepo.getTotalSpentByBudgetId(budget.getId());
        BigDecimal newTotal = spentAmount.add(convertedAmount);

        if (newTotal.compareTo(budget.getAmount()) > 0) {
            throw new ExceedsBudgetException("Expenditure exceeds budget limit");
        }

        Expenditure expenditure = new Expenditure();
        expenditure.setBudget(budget);
        expenditure.setDescription(request.getDescription());
        expenditure.setAmount(request.getAmount());
        expenditure.setCurrency(request.getCurrency());
        expenditure.setDate(request.getDate());
        expenditure.setCategory(request.getCategory());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            throw new SecurityException("User not authenticated");
        }

        String username = auth.getName();
        User user = userRepo.findByUsername(username);
        if (user == null) {
            throw new UserNotFoundException("User not found: " + username);
        }

        expenditure.setSubmittedBy(user);
        expenditure.setStatus("PENDING");


        if (receipt != null && !receipt.isEmpty()) {
            if (receipt.getSize() > 5 * 1024 * 1024) {
                throw new IllegalArgumentException("Receipt file too large");
            }

            String contentType = receipt.getContentType();
            if (!List.of("image/jpeg", "image/png", "application/pdf").contains(contentType)) {
                throw new IllegalArgumentException("Invalid receipt file type");
            }

            expenditure.setReceipt(receipt.getBytes());
        }

        Expenditure savedExpenditure = expenditureRepo.save(expenditure);
        emailService.sendApprovalRequest(savedExpenditure);

        return savedExpenditure;
    }

    @Transactional
    public Expenditure approveExpenditure(int id, String status) throws UserNotFoundException {
        Expenditure expenditure = expenditureRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Expenditure not found"));

        if (!status.equals("APPROVED") && !status.equals("REJECTED")) {
            throw new RuntimeException("Invalid status");
        }
        expenditure.setStatus(status);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            throw new SecurityException("User not authenticated");
        }
        String username = auth.getName();
        User user = userRepo.findByUsername(username);
        if (user == null) {
            throw new UserNotFoundException("User not found: " + username);
        }
        expenditure.setApprovedBy(user);

        Expenditure updatedExpenditure = expenditureRepo.save(expenditure);

        if (status.equals("APPROVED")) {
            BigDecimal spentAmount = expenditureRepo.findByBudgetId(expenditure.getBudget().getId())
                    .stream().map(Expenditure::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal limit = expenditure.getBudget().getAmount().multiply(expenditure.getBudget().getThreshold())
                    .divide(new BigDecimal(100));

            if (spentAmount.compareTo(limit) >= 0) {
                emailService.sendBudgetLimitWarning(expenditure.getBudget(), spentAmount);
            }
        }
        return updatedExpenditure;

    }

    public List<Expenditure> getAllExpenditure() {
        return expenditureRepo.findAll();
    }

    public Expenditure getExpenditureById(int id) throws ResourceNotFoundException {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid expenditure ID: " + id);
        }
        return expenditureRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expenditure not found with ID: " + id));

    }

    @Transactional
    public Expenditure updateExpenditure(int id, Expenditure expenditureDetails, MultipartFile receipt) throws CurrencyConversionException, UserNotFoundException, ResourceNotFoundException, MessagingException {
        Expenditure expenditure = getExpenditureById(id);
        String oldDetails = expenditure.toString();
        expenditure.setDescription(expenditureDetails.getDescription());
        expenditure.setAmount(expenditureDetails.getAmount());
        expenditure.setDate(expenditureDetails.getDate());
        expenditure.setCategory(expenditureDetails.getCategory());
        expenditure.setCurrency(expenditureDetails.getCurrency());
        expenditure.setStatus("PENDING");

        Budget budget = validateAndGetBudget(expenditure.getCategory(), expenditure.getDate());
        BigDecimal convertedAmount;
        try {
            convertedAmount = currencyCoversionService.convert(
                    expenditure.getAmount(), expenditure.getCurrency(), budget.getCurrency());
        } catch (Exception e) {
            throw new CurrencyConversionException("Failed to convert currency: " + e.getMessage());
        }
        expenditure.setAmount(convertedAmount);
        expenditure.setCurrency(budget.getCurrency());
        expenditure.setBudget(budget);

        if (receipt != null && !receipt.isEmpty()) {
            try {
                if (receipt.getSize() > 5 * 1024 * 1024) {
                    throw new IllegalArgumentException("Receipt file too large");
                }
                String contentType = receipt.getContentType();
                if (!List.of("image/jpeg", "image/png", "application/pdf").contains(contentType)) {
                    throw new IllegalArgumentException("Invalid receipt file type");
                }
                expenditure.setReceipt(receipt.getBytes());
            } catch (IOException e) {
                throw new RuntimeException("Failed to process receipt", e);
            }
        }

        Expenditure updatedExpenditure = expenditureRepo.save(expenditure);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            throw new SecurityException("User not authenticated");
        }
        String username = auth.getName();
        User user = userRepo.findByUsername(username);
        if (user == null) {
            throw new UserNotFoundException("User not found: " + username);
        }
        emailService.sendApprovalRequest(updatedExpenditure);
        return updatedExpenditure;
    }

    @Transactional
    public void deleteExpenditure(int id) throws ResourceNotFoundException {
        Expenditure expenditure = getExpenditureById(id);
        expenditureRepo.deleteById(id);

    }

    public List<Expenditure> getExpendituresByCategory(String category) {


        try (Connection connection = dataSource.getConnection()) {

            connection.setAutoCommit(true);
            return expenditureRepo.findByCategory(category);
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;

    }

    public List<Expenditure> getExpenditrureByDateRange(LocalDate startDate, LocalDate endDate) {
        return expenditureRepo.findByDateBetween(startDate, endDate);
    }

    public List<Expenditure> getPendingExpenditures() {
        List<Expenditure> pendingExpenditures = expenditureRepo.findByStatus("PENDING");
        logger.info("Retrieved {} pending expenditures", pendingExpenditures.size());
        return pendingExpenditures;
    }

    public byte[] getReceipt(int id) throws ExpenditureNotFoundException {
        Expenditure expenditure = expenditureRepo.findById(id)
                .orElseThrow(() -> new ExpenditureNotFoundException("Expenditure not found with ID: " + id));
        if (expenditure.getReceipt() == null) {
            throw new ExpenditureNotFoundException("No receipt found for expenditure with ID: " + id);
        }
        return expenditure.getReceipt();

    }



    public List<Object[]> getCategoryApprovedReport() {
        List<Object[]> report = expenditureRepo.getCategoryApprovedExpenditure();
        return report;
    }

    private Budget validateAndGetBudget(String category, LocalDate date) {
        return budgetRepo.findByCategory(category)
                .stream()
                .filter(b -> b.getStartDate().isBefore(date) && b.getEndDate().isAfter(date))
                .findFirst()
                .orElseThrow(() -> new BudgetNotFoundException("No valid budget found for category and date"));
    }
}
