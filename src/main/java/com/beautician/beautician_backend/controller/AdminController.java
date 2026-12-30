package com.beautician.beautician_backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.model.Booking;
import com.beautician.beautician_backend.model.User;

import com.beautician.beautician_backend.service.BeauticianService;
import com.beautician.beautician_backend.service.BookingService;
import com.beautician.beautician_backend.service.UserService;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final BeauticianService beauticianService;
    private final BookingService bookingService;

    public AdminController(
            UserService userService,
            BeauticianService beauticianService,
            BookingService bookingService) {

        this.userService = userService;
        this.beauticianService = beauticianService;
        this.bookingService = bookingService;
    }

    // View all users
    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }

    // View all beauticians
    @GetMapping("/beauticians")
    public List<Beautician> getAllBeauticians() {
        return beauticianService.getAllBeauticians();
    }

    // View all bookings
    @GetMapping("/bookings")
    public List<Booking> getAllBookings() {
        return bookingService.getAllBookings();
    }

    // Delete a beautician
    @DeleteMapping("/beauticians/{id}")
    public ResponseEntity<String> deleteBeautician(@PathVariable Long id) {

        beauticianService.deleteBeautician(id);

        return ResponseEntity.ok("Beautician deleted successfully");
    }
}