package com.retirement.controller;

import com.retirement.batch.CsvImportService;
import com.retirement.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller for CSV import operations.
 */
@RestController
@RequestMapping("/api/admin/import")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class ImportController {

    private final CsvImportService csvImportService;

    /**
     * Import employees from CSV file.
     */
    @PostMapping("/employees")
    public ResponseEntity<CsvImportService.ImportResult> importEmployees(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails adminDetails) {

        log.info("Received CSV import request from admin: {}", adminDetails.getUsername());

        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new CsvImportService.ImportResult(0, 0, 0, 0, "File is empty"));
        }

        if (!file.getOriginalFilename().toLowerCase().endsWith(".csv")) {
            return ResponseEntity.badRequest()
                    .body(new CsvImportService.ImportResult(0, 0, 0, 0, "File must be a CSV"));
        }

        CsvImportService.ImportResult result = csvImportService.importEmployeesFromCsv(
                file, adminDetails.getId(), adminDetails.getUsername()
        );

        return ResponseEntity.ok(result);
    }

    /**
     * Get sample CSV template.
     */
    @GetMapping("/template")
    public ResponseEntity<String> getTemplate() {
        String template = "username,password,email,firstName,lastName,salary,hireDate,dateOfBirth\n" +
                "jsmith,password123,john.smith@example.com,John,Smith,75000.00,2020-01-15,1985-03-20\n" +
                "jdoe,password456,jane.doe@example.com,Jane,Doe,85000.00,2019-06-01,1990-07-10\n";

        return ResponseEntity.ok()
                .header("Content-Type", "text/csv")
                .header("Content-Disposition", "attachment; filename=employee_import_template.csv")
                .body(template);
    }
}
