package com.glowbook.payment;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("refunds")
public class Refund {
	@Id
	private String id;
	private String bookingId;
	private String providerRefundId;
	private String reason;
	private long amountMinor;
	private String currency;
	private RefundStatus status;
	private Instant createdAt;
	private Instant updatedAt;

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public String getBookingId() { return bookingId; }
	public void setBookingId(String bookingId) { this.bookingId = bookingId; }
	public String getProviderRefundId() { return providerRefundId; }
	public void setProviderRefundId(String providerRefundId) { this.providerRefundId = providerRefundId; }
	public String getReason() { return reason; }
	public void setReason(String reason) { this.reason = reason; }
	public long getAmountMinor() { return amountMinor; }
	public void setAmountMinor(long amountMinor) { this.amountMinor = amountMinor; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public RefundStatus getStatus() { return status; }
	public void setStatus(RefundStatus status) { this.status = status; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
