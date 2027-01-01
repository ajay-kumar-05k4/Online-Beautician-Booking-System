package com.beautician.beautician_backend.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautician.beautician_backend.model.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByBeauticianNameAndBookingDateAndBookingTimeAndBookingStatusNot(
            String beauticianName,
            LocalDate bookingDate,
            LocalTime bookingTime,
            String bookingStatus
    );

    List<Booking> findByClientEmail(String clientEmail);

    List<Booking> findByBeauticianName(String beauticianName);
}