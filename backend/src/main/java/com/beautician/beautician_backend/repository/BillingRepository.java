package com.beautician.beautician_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautician.beautician_backend.model.Billing;

public interface BillingRepository extends JpaRepository<Billing, Long> {

    List<Billing> findByClientEmail(String clientEmail);

    List<Billing> findByBeauticianName(String beauticianName);
}