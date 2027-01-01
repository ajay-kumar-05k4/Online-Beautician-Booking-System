package com.glowbook.booking;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("bookings")
@CompoundIndex(name = "ix_booking_staff_status_start", def = "{'profileId': 1, 'status': 1, 'startAt': 1}")
@CompoundIndex(name = "ix_booking_customer_start", def = "{'customerId': 1, 'startAt': -1}")
public class Booking {
	@Id
	private String idempotencyHash;
	@Indexed(unique = true, name = "uk_booking_public_id")
	private String bookingId;
	private String customerId;
	private String salonId;
	private String serviceId;
	private String profileId;
	private String lockId;
	private Instant startAt;
	private Instant endAt;
	private BigDecimal price;
	private String currency;
	private BookingStatus status;
	private ServiceLocation serviceLocation;
	private String homeAddress;
	private BookingPaymentMethod paymentMethod;
	private Instant createdAt;
	private Instant updatedAt;

	public String getIdempotencyHash() { return idempotencyHash; }
	public void setIdempotencyHash(String idempotencyHash) { this.idempotencyHash = idempotencyHash; }
	public String getBookingId() { return bookingId; }
	public void setBookingId(String bookingId) { this.bookingId = bookingId; }
	public String getCustomerId() { return customerId; }
	public void setCustomerId(String customerId) { this.customerId = customerId; }
	public String getSalonId() { return salonId; }
	public void setSalonId(String salonId) { this.salonId = salonId; }
	public String getServiceId() { return serviceId; }
	public void setServiceId(String serviceId) { this.serviceId = serviceId; }
	public String getProfileId() { return profileId; }
	public void setProfileId(String profileId) { this.profileId = profileId; }
	public String getLockId() { return lockId; }
	public void setLockId(String lockId) { this.lockId = lockId; }
	public Instant getStartAt() { return startAt; }
	public void setStartAt(Instant startAt) { this.startAt = startAt; }
	public Instant getEndAt() { return endAt; }
	public void setEndAt(Instant endAt) { this.endAt = endAt; }
	public BigDecimal getPrice() { return price; }
	public void setPrice(BigDecimal price) { this.price = price; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public BookingStatus getStatus() { return status; }
	public void setStatus(BookingStatus status) { this.status = status; }
	public ServiceLocation getServiceLocation() { return serviceLocation; }
	public void setServiceLocation(ServiceLocation serviceLocation) { this.serviceLocation = serviceLocation; }
	public String getHomeAddress() { return homeAddress; }
	public void setHomeAddress(String homeAddress) { this.homeAddress = homeAddress; }
	public BookingPaymentMethod getPaymentMethod() { return paymentMethod; }
	public void setPaymentMethod(BookingPaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
