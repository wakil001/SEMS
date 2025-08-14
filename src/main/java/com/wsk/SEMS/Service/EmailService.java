package com.wsk.SEMS.Service;

import com.wsk.SEMS.Model.Budget;
import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Model.User;
import com.wsk.SEMS.Repo.UserRepo;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final UserRepo userRepo;
    private final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public EmailService(JavaMailSender mailSender, UserRepo userRepo) {
        this.mailSender = mailSender;
        this.userRepo = userRepo;
    }

    public void sendBudgetLimitWarning(Budget budget, BigDecimal currentTotal){
        if(budget == null || currentTotal == null){
            throw new IllegalArgumentException("Budget and current total cannot be null");
        }
        if(currentTotal.compareTo(BigDecimal.ZERO) < 0){
                throw new IllegalArgumentException("Current total cannot be negative");
        }
        List<User> admins = userRepo.findAll().stream().filter(u -> u.getRoles().contains("ADMIN"))
                .collect(Collectors.toList());

        if(admins.isEmpty()){
            throw new IllegalStateException("No admin users found to send budget limit waring");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(admins.stream().map(User::getEmail).toArray(String[]::new));
        message.setSubject("Budget Limit Warning: " + budget.getCategory());
        message.setText(String.format(
                "The budget for %s has reached %.2%% of its allocated amout.\n" +
                        "Current expenditure: %s %s\n"+
                        "Budget limit: %s %s\n"+
                        "Period: %s to %s",
                budget.getCategory(),currentTotal.divide(budget.getAmount(),4,BigDecimal.ROUND_HALF_UP)
                        .multiply(new BigDecimal("100")).doubleValue(),
                currentTotal.toString(),
                budget.getCurrency(),
                budget.getAmount().toString(),
                budget.getCurrency(),
                budget.getStartDate().format(DATE_FORMATTER),
                budget.getEndDate().format(DATE_FORMATTER)
        ));

        try{
            mailSender.send(message);
        }catch(MailException ex){
           throw new RuntimeException("Failed to send budget limit warning email",ex);
        }
    }

    public void sendApprovalRequest(Expenditure expenditure) throws MessagingException {
        if (expenditure == null || expenditure.getDescription() == null || expenditure.getCategory() == null ||
                expenditure.getAmount() == null || expenditure.getCurrency() == null ||
                expenditure.getDate() == null || expenditure.getSubmittedBy() == null) {
            throw new IllegalArgumentException("Expenditure details not complete");
        }

        List<User> admins = userRepo.findAdmins();
        if (admins.isEmpty()) {
            throw new IllegalArgumentException("No admin users found to send approval request");
        }


        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);


        helper.setTo(admins.stream().map(User::getEmail).toArray(String[]::new));
        helper.setSubject("New Expenditure Approval Request: " + expenditure.getDescription());


        String emailBody = String.format(
                "A new expenditure requires your approval:\n" +
                        "Description: %s\n" +
                        "Category: %s\n" +
                        "Amount: %s %s\n" +
                        "Date: %s\n" +
                        "Submitted By: %s\n" +
                        "Receipt: %s",
                expenditure.getDescription(),
                expenditure.getCategory(),
                expenditure.getAmount().toString(),
                expenditure.getCurrency(),
                expenditure.getDate().format(DATE_FORMATTER),
                expenditure.getSubmittedBy().getUsername(),
                expenditure.getReceipt() != null ? "Attached" : "None"
        );
        helper.setText(emailBody);

        if (expenditure.getReceipt() != null) {
            try {
                byte[] receiptData = expenditure.getReceipt();
                ByteArrayResource resource = new ByteArrayResource(receiptData);
                helper.addAttachment("receipt.pdf", resource);
            } catch (Exception e) {
                throw new MessagingException("Failed to attach receipt", e);
            }
        }

        try {
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send approval request email", e);
        }
    }
    public void sendWeeklyReport(byte[] report, LocalDateTime startDate, LocalDateTime end) {

        if(report == null || report.length == 0){
            throw new IllegalArgumentException("Report data cannot be empty");
        }
        if(startDate == null || end == null){
            throw  new IllegalArgumentException("Start and dated cannot be null");
        }
        if(startDate.isAfter(end)){
            throw new IllegalArgumentException("Start date must be before or equal to end date");
        }


        List<User> admins = userRepo.findAdmins();

        if(admins.isEmpty()){
            throw new IllegalStateException("No admin users found to send weekly report");
        }

        MimeMessage message = mailSender.createMimeMessage();

        try{
            MimeMessageHelper helper = new MimeMessageHelper(message,true);
            helper.setTo(admins.stream().map(User::getEmail).toArray(String[]::new));
            helper.setSubject("Weekly expenditure report: " + startDate.format(DATE_FORMATTER)+ " to " + end.format(DATE_FORMATTER));
            helper.setText("Please find attached the weekly expenditure report. ");
            helper.addAttachment("weekly_report.pdf",new ByteArrayResource(report),"application/pdf");
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("No admin users found to send weekly report");
        }

    }
}

