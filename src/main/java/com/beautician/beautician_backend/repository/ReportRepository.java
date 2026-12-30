package com.beautician.beautician_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautician.beautician_backend.model.Report;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByClientEmail(String clientEmail);

    List<Report> findByBeauticianName(String beauticianName);
}