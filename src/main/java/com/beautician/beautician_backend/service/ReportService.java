package com.beautician.beautician_backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.beautician.beautician_backend.model.Report;
import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.repository.ReportRepository;
import com.beautician.beautician_backend.repository.BeauticianRepository;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final BeauticianRepository beauticianRepository;

    public ReportService(
            ReportRepository reportRepository,
            BeauticianRepository beauticianRepository) {

        this.reportRepository = reportRepository;
        this.beauticianRepository = beauticianRepository;
    }

    public Report addReport(Report report, String email, String role) {

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            report.setBeauticianName(beautician.getName());

        } else if (!role.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return reportRepository.save(report);
    }

    public List<Report> getAllReports(String email, String role) {

        if (role.equals("ADMIN")) {
            return reportRepository.findAll();
        }

        if (role.equals("CLIENT")) {
            return reportRepository.findByClientEmail(email);
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            return reportRepository.findByBeauticianName(
                    beautician.getName());
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    public Report getReportById(Long id, String email, String role) {

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return null;
        }

        checkAccess(report, email, role);

        return report;
    }

    public Report updateReport(
            Long id, Report updatedReport, String email, String role) {

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            return null;
        }

        checkBeauticianAccess(report, email, role);

        report.setReportDate(updatedReport.getReportDate());
        report.setDescription(updatedReport.getDescription());
        report.setAmount(updatedReport.getAmount());

        return reportRepository.save(report);
    }

    public void deleteReport(Long id, String email, String role) {

        Report report = reportRepository.findById(id).orElse(null);

        if (report == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        checkBeauticianAccess(report, email, role);

        reportRepository.delete(report);
    }

    private void checkAccess(Report report, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("CLIENT") &&
                email.equals(report.getClientEmail())) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician != null &&
                    beautician.getName().equals(
                            report.getBeauticianName())) {
                return;
            }
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private void checkBeauticianAccess(
            Report report, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician != null &&
                    beautician.getName().equals(
                            report.getBeauticianName())) {
                return;
            }
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}