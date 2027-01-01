package com.glowbook.review;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("reviews")
@CompoundIndex(name = "ix_review_salon_visible_created", def = "{'salonId': 1, 'visible': 1, 'createdAt': -1}")
public class Review {
	@Id
	private String bookingId;
	private String customerId;
	private String salonId;
	private String beauticianProfileId;
	private int rating;
	private String comment;
	private boolean visible;
	private Instant createdAt;
	private Instant updatedAt;

	public String getBookingId() { return bookingId; }
	public void setBookingId(String bookingId) { this.bookingId = bookingId; }
	public String getCustomerId() { return customerId; }
	public void setCustomerId(String customerId) { this.customerId = customerId; }
	public String getSalonId() { return salonId; }
	public void setSalonId(String salonId) { this.salonId = salonId; }
	public String getBeauticianProfileId() { return beauticianProfileId; }
	public void setBeauticianProfileId(String beauticianProfileId) { this.beauticianProfileId = beauticianProfileId; }
	public int getRating() { return rating; }
	public void setRating(int rating) { this.rating = rating; }
	public String getComment() { return comment; }
	public void setComment(String comment) { this.comment = comment; }
	public boolean isVisible() { return visible; }
	public void setVisible(boolean visible) { this.visible = visible; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
