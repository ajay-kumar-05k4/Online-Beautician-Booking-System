package com.beautician.beautician_backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.beautician.beautician_backend.model.Appointment;
import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.repository.AppointmentRepository;
import com.beautician.beautician_backend.repository.BeauticianRepository;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final BeauticianRepository beauticianRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            BeauticianRepository beauticianRepository) {

        this.appointmentRepository = appointmentRepository;
        this.beauticianRepository = beauticianRepository;
    }

    public Appointment addAppointment(
            Appointment appointment, String email, String role) {

        if (role.equals("CLIENT")) {
            appointment.setClientEmail(email);
        } else if (!role.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return appointmentRepository.save(appointment);
    }

    public List<Appointment> getAllAppointments(
            String email, String role) {

        if (role.equals("ADMIN")) {
            return appointmentRepository.findAll();
        }

        if (role.equals("CLIENT")) {
            return appointmentRepository.findByClientEmail(email);
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            return appointmentRepository.findByBeauticianName(
                    beautician.getName());
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    public Appointment getAppointmentById(
            Long id, String email, String role) {

        Appointment appointment =
                appointmentRepository.findById(id).orElse(null);

        if (appointment == null) {
            return null;
        }

        checkAccess(appointment, email, role);

        return appointment;
    }

    public Appointment updateAppointment(
            Long id, Appointment updatedAppointment,
            String email, String role) {

        Appointment appointment =
                appointmentRepository.findById(id).orElse(null);

        if (appointment == null) {
            return null;
        }

        checkAccess(appointment, email, role);

        appointment.setAppointmentDate(
                updatedAppointment.getAppointmentDate());

        appointment.setDescription(
                updatedAppointment.getDescription());

        return appointmentRepository.save(appointment);
    }

    public void deleteAppointment(Long id, String email, String role) {

        Appointment appointment =
                appointmentRepository.findById(id).orElse(null);

        if (appointment == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        checkAccess(appointment, email, role);

        appointmentRepository.delete(appointment);
    }

    private void checkAccess(
            Appointment appointment, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("CLIENT") &&
                email.equals(appointment.getClientEmail())) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician != null &&
                    beautician.getName().equals(
                            appointment.getBeauticianName())) {
                return;
            }
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}