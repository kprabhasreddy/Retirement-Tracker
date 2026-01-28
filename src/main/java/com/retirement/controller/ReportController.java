package com.retirement.controller;

import com.itextpdf.text.DocumentException;
import com.retirement.security.CustomUserDetails;
import com.retirement.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * REST controller for report generation.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Slf4j
public class ReportController {

    private final ReportService reportService;

    /**
     * Generate yearly PDF report for current user.
     */
    @GetMapping("/yearly/pdf")
    public ResponseEntity<byte[]> generateYearlyPdfReport(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Integer year) throws DocumentException {

        int targetYear = year != null ? year : LocalDate.now().getYear();

        byte[] pdfBytes = reportService.generateYearlyReportPdf(userDetails.getId(), targetYear);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment",
                "401k_statement_" + targetYear + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    /**
     * Generate yearly CSV report for current user.
     */
    @GetMapping("/yearly/csv")
    public ResponseEntity<String> generateYearlyCsvReport(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Integer year) {

        int targetYear = year != null ? year : LocalDate.now().getYear();

        String csvContent = reportService.generateYearlyReportCsv(userDetails.getId(), targetYear);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment",
                "401k_contributions_" + targetYear + ".csv");

        return ResponseEntity.ok()
                .headers(headers)
                .body(csvContent);
    }

    /**
     * Generate PDF report for a specific employee (admin only).
     */
    @GetMapping("/employee/{employeeId}/pdf")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> generateEmployeePdfReport(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer year) throws DocumentException {

        int targetYear = year != null ? year : LocalDate.now().getYear();

        byte[] pdfBytes = reportService.generateYearlyReportPdf(employeeId, targetYear);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment",
                "401k_statement_employee_" + employeeId + "_" + targetYear + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    /**
     * Generate admin summary PDF report.
     */
    @GetMapping("/admin/summary/pdf")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> generateAdminSummaryPdf() throws DocumentException {

        byte[] pdfBytes = reportService.generateAdminSummaryPdf();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment",
                "401k_plan_summary_" + LocalDate.now() + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }
}
