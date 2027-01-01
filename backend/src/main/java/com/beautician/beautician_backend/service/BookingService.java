package com.beautician.beautician_backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.beautician.beautician_backend.model.Booking;
import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.repository.BookingRepository;
import com.beautician.beautician_backend.repository.BeauticianRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BeauticianRepository beauticianRepository;

    public BookingService(
            BookingRepository bookingRepository,
            BeauticianRepository beauticianRepository) {

        this.bookingRepository = bookingRepository;
        this.beauticianRepository = beauticianRepository;
    }

    // Add booking
    public Booking addBooking(Booking booking, String email, String role) {

        if (role.equals("CLIENT")) {
            booking.setClientEmail(email);
        } else if (!role.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        boolean slotExists =
                bookingRepository
                .existsByBeauticianNameAndBookingDateAndBookingTimeAndBookingStatusNot(
                        booking.getBeauticianName(),
                        booking.getBookingDate(),
                        booking.getBookingTime(),
                        "REJECTED"
                );

        if (slotExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This beautician is already booked for this time slot"
            );
        }

        booking.setBookingStatus("PENDING");

        return bookingRepository.save(booking);
    }

    // Get bookings based on role
    public List<Booking> getAllBookings(String email, String role) {

        if (role.equals("ADMIN")) {
            return bookingRepository.findAll();
        }

        if (role.equals("CLIENT")) {
            return bookingRepository.findByClientEmail(email);
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            return bookingRepository.findByBeauticianName(
                    beautician.getName()
            );
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    // Get booking by ID
    public Booking getBookingById(Long id, String email, String role) {

        Booking booking = bookingRepository.findById(id).orElse(null);

        if (booking == null) {
            return null;
        }

        checkAccess(booking, email, role);

        return booking;
    }
public List<Booking> getAllBookings() {
    return bookingRepository.findAll();
}
    // Delete booking
    public void deleteBooking(Long id, String email, String role) {

        Booking booking = bookingRepository.findById(id).orElse(null);

        if (booking == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (!role.equals("ADMIN") &&
                !(role.equals("CLIENT") &&
                  booking.getClientEmail().equals(email))) {

            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        bookingRepository.delete(booking);
    }

    // Accept booking
    public Booking acceptBooking(Long id, String email, String role) {

        Booking booking = bookingRepository.findById(id).orElse(null);

        if (booking == null) {
            return null;
        }

        checkBeauticianAccess(booking, email, role);

        booking.setBookingStatus("ACCEPTED");

        return bookingRepository.save(booking);
    }

    // Reject booking
    public Booking rejectBooking(Long id, String email, String role) {

        Booking booking = bookingRepository.findById(id).orElse(null);

        if (booking == null) {
            return null;
        }

        checkBeauticianAccess(booking, email, role);

        booking.setBookingStatus("REJECTED");

        return bookingRepository.save(booking);
    }

    // Check whether the user owns this booking
    private void checkAccess(
            Booking booking, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("CLIENT") &&
                booking.getClientEmail().equals(email)) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician != null &&
                    booking.getBeauticianName().equals(
                            beautician.getName())) {
                return;
            }
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    // Only assigned beautician or admin can accept/reject
    private void checkBeauticianAccess(
            Booking booking, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {

            Beautician beautician =
                    beauticianRepository.findByEmail(email);

            if (beautician != null &&
                    booking.getBeauticianName().equals(
                            beautician.getName())) {
                return;
            }
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}