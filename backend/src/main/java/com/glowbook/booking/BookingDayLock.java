package com.glowbook.booking;

import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("booking_day_locks")
public class BookingDayLock {
	@Id
	private String id;
	private List<BookingInterval> reservations;

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public List<BookingInterval> getReservations() { return reservations; }
	public void setReservations(List<BookingInterval> reservations) { this.reservations = reservations; }
}
