package com.beautician.beautician_backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.beautician.beautician_backend.model.Appointment;
import com.beautician.beautician_backend.service.AppointmentService;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    private String getRole(Authentication auth) {
        return auth.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                .replace("ROLE_", "");
    }

    @PostMapping
    public ResponseEntity<Appointment> addAppointment(
            @RequestBody Appointment appointment,
            Authentication auth) {

        return ResponseEntity.ok(
                appointmentService.addAppointment(
                        appointment, auth.getName(), getRole(auth)));
    }

    @GetMapping
    public ResponseEntity<List<Appointment>> getAllAppointments(
            Authentication auth) {

        return ResponseEntity.ok(
                appointmentService.getAllAppointments(
                        auth.getName(), getRole(auth)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getAppointmentById(
            @PathVariable Long id, Authentication auth) {

        Appointment appointment =
                appointmentService.getAppointmentById(
                        id, auth.getName(), getRole(auth));

        if (appointment == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(appointment);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateAppointment(
            @PathVariable Long id,
            @RequestBody Appointment appointment,
            Authentication auth) {

        Appointment updated =
                appointmentService.updateAppointment(
                        id, appointment, auth.getName(), getRole(auth));

        if (updated == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteAppointment(
            @PathVariable Long id, Authentication auth) {

        appointmentService.deleteAppointment(
                id, auth.getName(), getRole(auth));

        return ResponseEntity.ok(
                "Appointment deleted successfully");
    }
}