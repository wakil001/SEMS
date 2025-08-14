package com.wsk.SEMS.Service;

import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.mail.MessagingException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class ScheduledReportService {

    private final ReportService reportService;
    private final EmailService emailService;

    private static final ZoneId TIME_ZONE = ZoneId.of("Africa/Lagos");
    public ScheduledReportService(ReportService reportService, EmailService emailService) {
        this.reportService = reportService;
        this.emailService = emailService;
    }

    @Scheduled(cron = "0 0 8 * * MON",zone = "Africa/Lagos")
    public void generateWeeklyReport(){
       LocalDate endDate = LocalDate.now(TIME_ZONE);
       LocalDate startDate = endDate.minusDays(7);
       LocalDateTime startDateTime = startDate.atStartOfDay();
       LocalDateTime endDateTime = endDate.atTime(23,59,59,99999999);
           byte[] report = reportService.generateExpenditureReport(startDate,endDate);
           if(report == null || report.length == 0) {
               return;
           }
           emailService.sendWeeklyReport(report,startDateTime,endDateTime);

    }

}
