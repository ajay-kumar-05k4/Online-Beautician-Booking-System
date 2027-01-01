package com.beautician.beautician_backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.beautician.beautician_backend.model.Booking;
import com.beautician.beautician_backend.service.BookingService;

@RestController
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    private String getRole(Authentication auth) {
        return auth.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                .replace("ROLE_", "");
    }

    // Add booking
    @PostMapping
    public ResponseEntity<Booking> addBooking(
            @RequestBody Booking booking,
            Authentication auth) {

        return ResponseEntity.ok(
                bookingService.addBooking(
                        booking,
                        auth.getName(),
                        getRole(auth)
                )
        );
    }

    // Get bookings
    @GetMapping
    public ResponseEntity<List<Booking>> getAllBookings(
            Authentication auth) {

        return ResponseEntity.ok(
                bookingService.getAllBookings(
                        auth.getName(),
                        getRole(auth)
                )
        );
    }

    // Get booking by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getBookingById(
            @PathVariable Long id,
            Authentication auth) {

        Booking booking = bookingService.getBookingById(
                id,
                auth.getName(),
                getRole(auth)
        );

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(booking);
    }

    // Cancel booking
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteBooking(
            @PathVariable Long id,
            Authentication auth) {

        bookingService.deleteBooking(
                id,
                auth.getName(),
                getRole(auth)
        );

        return ResponseEntity.ok("Booking cancelled successfully");
    }

    // Accept booking
    @PutMapping("/{id}/accept")
    public ResponseEntity<?> acceptBooking(
            @PathVariable Long id,
            Authentication auth) {

        Booking booking = bookingService.acceptBooking(
                id,
                auth.getName(),
                getRole(auth)
        );

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(booking);
    }

    // Reject booking
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> rejectBooking(
            @PathVariable Long id,
            Authentication auth) {

        Booking booking = bookingService.rejectBooking(
                id,
                auth.getName(),
                getRole(auth)
        );

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(booking);
    }
}