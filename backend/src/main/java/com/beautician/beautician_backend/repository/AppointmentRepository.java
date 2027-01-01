package com.beautician.beautician_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautician.beautician_backend.model.Appointment;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByClientEmail(String clientEmail);

    List<Appointment> findByBeauticianName(String beauticianName);
}