package com.glowbook.waitlist;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("waitlist_entries")
@CompoundIndex(name = "uk_waitlist_customer_request",
		def = "{'customerId': 1, 'serviceId': 1, 'date': 1, 'profileId': 1}",
		unique = true)
@CompoundIndex(name = "ix_waitlist_slot_status",
		def = "{'serviceId': 1, 'date': 1, 'status': 1}")
public class WaitlistEntry {
	@Id
	private String id;
	private String customerId;
	private String salonId;
	private String serviceId;
	private String profileId;
	private LocalDate date;
	private WaitlistStatus status;
	private Instant createdAt;
	private Instant updatedAt;

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public String getCustomerId() { return customerId; }
	public void setCustomerId(String customerId) { this.customerId = customerId; }
	public String getSalonId() { return salonId; }
	public void setSalonId(String salonId) { this.salonId = salonId; }
	public String getServiceId() { return serviceId; }
	public void setServiceId(String serviceId) { this.serviceId = serviceId; }
	public String getProfileId() { return profileId; }
	public void setProfileId(String profileId) { this.profileId = profileId; }
	public LocalDate getDate() { return date; }
	public void setDate(LocalDate date) { this.date = date; }
	public WaitlistStatus getStatus() { return status; }
	public void setStatus(WaitlistStatus status) { this.status = status; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
