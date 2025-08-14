package com.wsk.SEMS.Controller;

import com.wsk.SEMS.DTO.DashboardSummary;
import com.wsk.SEMS.Service.DashBoardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashBoardService dashBoardService;

    public DashboardController(DashBoardService dashBoardService) {
        this.dashBoardService = dashBoardService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'VIEWER')")
    public ResponseEntity<DashboardSummary> getDashboardSummary(@RequestParam String date) {

        try{
            LocalDate localDate = LocalDate.parse(date);
            DashboardSummary summary = dashBoardService.getDashboardSummary(localDate);
            return ResponseEntity.ok(summary);
        } catch (DateTimeParseException e){
            throw new IllegalArgumentException("Invalid date format. Use YYYY-MM-DD",e);
        }
    }
}
