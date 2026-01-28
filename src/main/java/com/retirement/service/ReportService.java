package com.retirement.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.opencsv.CSVWriter;
import com.retirement.exception.EmployeeNotFoundException;
import com.retirement.model.Account;
import com.retirement.model.AuditAction;
import com.retirement.model.Contribution;
import com.retirement.model.Employee;
import com.retirement.repository.AccountRepository;
import com.retirement.repository.ContributionRepository;
import com.retirement.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

/**
 * Service for generating reports in PDF and CSV formats.
 * Demonstrates file generation and data aggregation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final EmployeeRepository employeeRepository;
    private final ContributionRepository contributionRepository;
    private final AccountRepository accountRepository;
    private final AuditService auditService;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy");
    private static final Font TITLE_FONT = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
    private static final Font HEADER_FONT = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD);
    private static final Font NORMAL_FONT = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);

    /**
     * Generate a yearly contribution report for an employee as PDF.
     */
    @Transactional(readOnly = true)
    public byte[] generateYearlyReportPdf(Long employeeId, int year) throws DocumentException {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        Account account = accountRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        List<Contribution> contributions = contributionRepository
                .findByEmployeeIdAndContributionDateBetween(
                        employeeId,
                        LocalDate.of(year, 1, 1),
                        LocalDate.of(year, 12, 31)
                );

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, baos);
        document.open();

        // Title
        Paragraph title = new Paragraph("401(k) Annual Statement - " + year, TITLE_FONT);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        // Employee Information
        document.add(new Paragraph("Employee Information", HEADER_FONT));
        document.add(new Paragraph("Name: " + employee.getFullName(), NORMAL_FONT));
        document.add(new Paragraph("Employee ID: " + employee.getId(), NORMAL_FONT));
        document.add(new Paragraph("Hire Date: " + employee.getHireDate().format(DATE_FORMAT), NORMAL_FONT));
        document.add(new Paragraph(" "));

        // Account Summary
        document.add(new Paragraph("Account Summary", HEADER_FONT));
        PdfPTable summaryTable = new PdfPTable(2);
        summaryTable.setWidthPercentage(60);
        summaryTable.setHorizontalAlignment(Element.ALIGN_LEFT);

        addTableRow(summaryTable, "Total Balance:", formatCurrency(account.getTotalBalance()));
        addTableRow(summaryTable, "Vested Balance:", formatCurrency(account.getVestedBalance()));
        addTableRow(summaryTable, "Vesting Percentage:", account.getVestingPercentage() + "%");
        addTableRow(summaryTable, "Your Contributions:", formatCurrency(account.getEmployeeContributions()));
        addTableRow(summaryTable, "Employer Match:", formatCurrency(account.getEmployerMatch()));

        document.add(summaryTable);
        document.add(new Paragraph(" "));

        // Contribution History
        document.add(new Paragraph("Contribution History - " + year, HEADER_FONT));

        if (contributions.isEmpty()) {
            document.add(new Paragraph("No contributions made in " + year, NORMAL_FONT));
        } else {
            PdfPTable historyTable = new PdfPTable(5);
            historyTable.setWidthPercentage(100);
            historyTable.setWidths(new float[]{2, 2, 2, 2, 2});

            // Headers
            addTableHeader(historyTable, "Date");
            addTableHeader(historyTable, "Type");
            addTableHeader(historyTable, "Your Contribution");
            addTableHeader(historyTable, "Employer Match");
            addTableHeader(historyTable, "Total");

            // Data rows
            BigDecimal totalEmployeeContrib = BigDecimal.ZERO;
            BigDecimal totalMatch = BigDecimal.ZERO;

            for (Contribution c : contributions) {
                historyTable.addCell(createCell(c.getContributionDate().format(DATE_FORMAT)));
                historyTable.addCell(createCell(c.getType().getDisplayName()));
                historyTable.addCell(createCell(formatCurrency(c.getAmount())));
                historyTable.addCell(createCell(formatCurrency(c.getMatchAmount())));
                historyTable.addCell(createCell(formatCurrency(c.getTotalContribution())));

                totalEmployeeContrib = totalEmployeeContrib.add(c.getAmount());
                totalMatch = totalMatch.add(c.getMatchAmount());
            }

            // Totals row
            addTableHeader(historyTable, "TOTAL");
            historyTable.addCell(createCell(""));
            addTableHeader(historyTable, formatCurrency(totalEmployeeContrib));
            addTableHeader(historyTable, formatCurrency(totalMatch));
            addTableHeader(historyTable, formatCurrency(totalEmployeeContrib.add(totalMatch)));

            document.add(historyTable);
        }

        // Footer
        document.add(new Paragraph(" "));
        document.add(new Paragraph("Generated on: " + LocalDate.now().format(DATE_FORMAT), NORMAL_FONT));

        document.close();

        // Audit log
        auditService.logAction(
                AuditAction.REPORT_GENERATED,
                "Report",
                null,
                employeeId,
                employee.getUsername(),
                "Generated yearly PDF report for " + year
        );

        log.info("Generated yearly PDF report for employee {} for year {}", employeeId, year);
        return baos.toByteArray();
    }

    /**
     * Generate a yearly contribution report as CSV.
     */
    @Transactional(readOnly = true)
    public String generateYearlyReportCsv(Long employeeId, int year) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        List<Contribution> contributions = contributionRepository
                .findByEmployeeIdAndContributionDateBetween(
                        employeeId,
                        LocalDate.of(year, 1, 1),
                        LocalDate.of(year, 12, 31)
                );

        StringWriter sw = new StringWriter();
        try (CSVWriter writer = new CSVWriter(sw)) {
            // Header
            writer.writeNext(new String[]{
                    "Date", "Type", "Employee Contribution", "Employer Match", "Total"
            });

            // Data rows
            for (Contribution c : contributions) {
                writer.writeNext(new String[]{
                        c.getContributionDate().format(DATE_FORMAT),
                        c.getType().name(),
                        c.getAmount().toString(),
                        c.getMatchAmount().toString(),
                        c.getTotalContribution().toString()
                });
            }
        } catch (Exception e) {
            log.error("Error generating CSV report", e);
            throw new RuntimeException("Failed to generate CSV report", e);
        }

        // Audit log
        auditService.logAction(
                AuditAction.REPORT_GENERATED,
                "Report",
                null,
                employeeId,
                employee.getUsername(),
                "Generated yearly CSV report for " + year
        );

        log.info("Generated yearly CSV report for employee {} for year {}", employeeId, year);
        return sw.toString();
    }

    /**
     * Generate an admin summary report of all employees.
     */
    @Transactional(readOnly = true)
    public byte[] generateAdminSummaryPdf() throws DocumentException {
        List<Employee> employees = employeeRepository.findByActiveTrue();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate());
        PdfWriter.getInstance(document, baos);
        document.open();

        // Title
        Paragraph title = new Paragraph("401(k) Plan Summary Report", TITLE_FONT);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        // Summary stats
        BigDecimal totalAUM = accountRepository.calculateTotalAUM();
        BigDecimal totalVested = accountRepository.calculateTotalVestedBalance();

        document.add(new Paragraph("Plan Statistics", HEADER_FONT));
        document.add(new Paragraph("Total Assets Under Management: " + formatCurrency(totalAUM), NORMAL_FONT));
        document.add(new Paragraph("Total Vested Balance: " + formatCurrency(totalVested), NORMAL_FONT));
        document.add(new Paragraph("Active Participants: " + employees.size(), NORMAL_FONT));
        document.add(new Paragraph(" "));

        // Employee table
        document.add(new Paragraph("Participant Summary", HEADER_FONT));

        PdfPTable table = new PdfPTable(6);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3, 2, 2, 2, 2, 1});

        addTableHeader(table, "Name");
        addTableHeader(table, "Hire Date");
        addTableHeader(table, "Total Balance");
        addTableHeader(table, "Vested Balance");
        addTableHeader(table, "YTD Contributions");
        addTableHeader(table, "Vesting %");

        for (Employee emp : employees) {
            Account account = accountRepository.findByEmployeeId(emp.getId()).orElse(null);
            if (account != null) {
                table.addCell(createCell(emp.getFullName()));
                table.addCell(createCell(emp.getHireDate().format(DATE_FORMAT)));
                table.addCell(createCell(formatCurrency(account.getTotalBalance())));
                table.addCell(createCell(formatCurrency(account.getVestedBalance())));
                table.addCell(createCell(formatCurrency(account.getYtdContributions())));
                table.addCell(createCell(account.getVestingPercentage() + "%"));
            }
        }

        document.add(table);

        // Footer
        document.add(new Paragraph(" "));
        document.add(new Paragraph("Generated on: " + LocalDate.now().format(DATE_FORMAT), NORMAL_FONT));

        document.close();

        log.info("Generated admin summary PDF report");
        return baos.toByteArray();
    }

    // Helper methods

    private void addTableHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, HEADER_FONT));
        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addTableRow(PdfPTable table, String label, String value) {
        table.addCell(createCell(label));
        table.addCell(createCell(value));
    }

    private PdfPCell createCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, NORMAL_FONT));
        cell.setPadding(5);
        return cell;
    }

    private String formatCurrency(BigDecimal amount) {
        return String.format("$%,.2f", amount);
    }
}
