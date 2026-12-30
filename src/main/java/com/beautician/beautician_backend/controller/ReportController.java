package com.beautician.beautician_backend.controller;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.beautician.beautician_backend.model.Report;
import com.beautician.beautician_backend.service.ReportService;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    private String getRole(Authentication auth) {
        return auth.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                .replace("ROLE_", "");
    }

    @PostMapping
    public ResponseEntity<Report> addReport(
            @RequestBody Report report,
            Authentication auth) {

        return ResponseEntity.ok(
                reportService.addReport(
                        report, auth.getName(), getRole(auth)));
    }

    @GetMapping
    public ResponseEntity<List<Report>> getAllReports(
            Authentication auth) {

        return ResponseEntity.ok(
                reportService.getAllReports(
                        auth.getName(), getRole(auth)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getReportById(
            @PathVariable Long id,
            Authentication auth) {

        Report report = reportService.getReportById(
                id, auth.getName(), getRole(auth));

        if (report == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(report);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateReport(
            @PathVariable Long id,
            @RequestBody Report report,
            Authentication auth) {

        Report updatedReport = reportService.updateReport(
                id, report, auth.getName(), getRole(auth));

        if (updatedReport == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updatedReport);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteReport(
            @PathVariable Long id,
            Authentication auth) {

        reportService.deleteReport(
                id, auth.getName(), getRole(auth));

        return ResponseEntity.ok("Report deleted successfully");
    }
}