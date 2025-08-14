package com.wsk.SEMS.Service;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import com.wsk.SEMS.Model.Expenditure;
import com.wsk.SEMS.Repo.ExpenditureRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportService {


    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ExpenditureRepo expenditureRepo;

    public ReportService(ExpenditureRepo expenditureRepo) {
        this.expenditureRepo = expenditureRepo;
    }
    @Transactional(readOnly = true)
    public byte[] generateExpenditureReport(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start and end dates cannot be null");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before or equal to end date");
        }


        List<Expenditure> expenditureList = expenditureRepo.findByDateBetweenAndStatus(startDate, endDate, "APPROVED");
        if (expenditureList.isEmpty()) {
            return null;
        }

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            document.add(new Paragraph("Expenditure Report")
                    .setFontSize(16));
            document.add(new Paragraph(String.format("Period: %s to %s",
                    startDate.format(DATE_FORMATTER), endDate.format(DATE_FORMATTER))));
            document.add(new Paragraph("\n"));


            float[] columnWidths = {2, 3, 2, 2, 2, 2, 2};
            Table table = new Table(UnitValue.createPercentArray(columnWidths))
                    .useAllAvailableWidth();

            // Add table headers
            table.addHeaderCell("Date");
            table.addHeaderCell("Description");
            table.addHeaderCell("Category");
            table.addHeaderCell("Amount");
            table.addHeaderCell("Currency");
            table.addHeaderCell("Status");
            table.addHeaderCell("Submitted By");

            // Add expenditure data
            for (Expenditure exp : expenditureList) {
                table.addCell(exp.getDate() != null ? exp.getDate().format(DATE_FORMATTER) : "N/A");
                table.addCell(exp.getDescription() != null ? exp.getDescription() : "N/A");
                table.addCell(exp.getCategory() != null ? exp.getCategory() : "N/A");
                table.addCell(exp.getAmount() != null ? String.format("%.2f", exp.getAmount()) : "0.00");
                table.addCell(exp.getCurrency() != null ? exp.getCurrency() : "N/A");
                table.addCell(exp.getStatus() != null ? exp.getStatus() : "N/A");
                table.addCell(exp.getSubmittedBy() != null && exp.getSubmittedBy().getUsername() != null
                        ? exp.getSubmittedBy().getUsername() : "N/A");
            }

            document.add(table);
            document.close();

            byte[] report = baos.toByteArray();
            return report;
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate expenditure report", e);
        }
    }
}