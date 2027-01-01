package com.glowbook.payment;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("payments")
public class Payment {
	@Id
	private String bookingId;
	@Indexed(unique = true, sparse = true)
	private String providerOrderId;
	private String providerPaymentId;
	private long amountMinor;
	private long refundedAmountMinor;
	private String currency;
	private PaymentStatus status;
	private Instant createdAt;
	private Instant updatedAt;

	public String getBookingId() { return bookingId; }
	public void setBookingId(String bookingId) { this.bookingId = bookingId; }
	public String getProviderOrderId() { return providerOrderId; }
	public void setProviderOrderId(String providerOrderId) { this.providerOrderId = providerOrderId; }
	public String getProviderPaymentId() { return providerPaymentId; }
	public void setProviderPaymentId(String providerPaymentId) { this.providerPaymentId = providerPaymentId; }
	public long getAmountMinor() { return amountMinor; }
	public void setAmountMinor(long amountMinor) { this.amountMinor = amountMinor; }
	public long getRefundedAmountMinor() { return refundedAmountMinor; }
	public void setRefundedAmountMinor(long refundedAmountMinor) { this.refundedAmountMinor = refundedAmountMinor; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public PaymentStatus getStatus() { return status; }
	public void setStatus(PaymentStatus status) { this.status = status; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
