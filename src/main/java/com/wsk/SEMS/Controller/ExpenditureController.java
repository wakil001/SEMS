package com.wsk.SEMS.Controller;

import com.wsk.SEMS.Exceptions.CurrencyConversionException;
import com.wsk.SEMS.Exceptions.ExceedsBudgetException;
import com.wsk.SEMS.Exceptions.ExpenditureNotFoundException;
import com.wsk.SEMS.Exceptions.UserNotFoundException;
import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Request.createExpenditureRequest;
import com.wsk.SEMS.Service.ExpenditureService;
import com.wsk.SEMS.Service.ResourceNotFoundException;
import jakarta.mail.MessagingException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/expenditures")
public class ExpenditureController {

    private final ExpenditureService expenditureService;


    public ExpenditureController(ExpenditureService expenditureService) {
        this.expenditureService = expenditureService;
    }

    @PostMapping(value = "/create",consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE')")
    public ResponseEntity<Expenditure> createExpenditure(@RequestPart("expenditure") createExpenditureRequest expenditure,
                                                         @RequestPart(value = "receipt",required = false)
                                                         MultipartFile receipt) throws IOException, UserNotFoundException, ExceedsBudgetException, MessagingException {
        Expenditure createdExpenditure = expenditureService.saveExpenditure(expenditure,receipt);
        return ResponseEntity.status(201).body(createdExpenditure);
    }

    @GetMapping("/getAll")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','VIEWER')")
    public ResponseEntity<List<Expenditure>> getAllExpenditures(){
        List<Expenditure> expenditures = expenditureService.getAllExpenditure();
        return ResponseEntity.ok(expenditures);
    }

    @GetMapping("/get/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','VIEWER')")
    public ResponseEntity<Expenditure> getExpenditureById(@PathVariable int id) throws ResourceNotFoundException {
        Expenditure expenditure = expenditureService.getExpenditureById(id);
        return ResponseEntity.ok(expenditure);
    }

    @PutMapping("/update/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCE')")
    public ResponseEntity<Expenditure> updateExpenditure(@PathVariable int id, @RequestPart("expenditure") Expenditure expenditure,
            @RequestPart(value = "receipt", required = false) MultipartFile receipt) throws Exception, UserNotFoundException, CurrencyConversionException {
        Expenditure updatedExpenditure = expenditureService.updateExpenditure(id, expenditure, receipt);
        return ResponseEntity.ok(updatedExpenditure);
    }

    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteExpenditure(@PathVariable int id) throws ResourceNotFoundException {
        expenditureService.deleteExpenditure(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/category/{category}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public ResponseEntity<List<Expenditure>> getExpendituresByCategory(@PathVariable String category) {
       List<Expenditure> expenditures = expenditureService.getExpendituresByCategory(category);
       return ResponseEntity.ok(expenditures);
    }


    @GetMapping("/dateRange")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public ResponseEntity<List<Expenditure>> getExpendituresByDateRange(@RequestParam String startDate, @RequestParam String endDate) {
        try {
            LocalDate start = LocalDate.parse(startDate);
            LocalDate end = LocalDate.parse(endDate);
            List<Expenditure> expenditures = expenditureService.getExpenditrureByDateRange(start, end);
            return ResponseEntity.ok(expenditures);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format. Use YYYY-MM-DD", e);
        }
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Expenditure>> getPendingExpenditures() {
        List<Expenditure> expenditures = expenditureService.getPendingExpenditures();
        return ResponseEntity.ok(expenditures);
    }

    @PutMapping("/approved/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Expenditure> approveExpenditure(@PathVariable int id, @RequestParam String status) throws UserNotFoundException {
        Expenditure expenditure =expenditureService.approveExpenditure(id, status);
        return ResponseEntity.ok(expenditure);
    }

    @GetMapping("/receipt/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public ResponseEntity<byte[]> getReceipt(@PathVariable int id) {
        try {
            byte[] receipt = expenditureService.getReceipt(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("inline", "receipt.pdf");
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(receipt);
        } catch (ExpenditureNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }

}

    @GetMapping("/categoryApprove")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public ResponseEntity<List<Object[]>> getCategoryApproveReport() {
        List<Object[]> report = expenditureService.getCategoryApprovedReport();
        return ResponseEntity.ok(report);
    }
}
