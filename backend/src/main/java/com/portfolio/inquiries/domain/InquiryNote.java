package com.portfolio.inquiries.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Private administrative note attached to an {@link Inquiry}.
 * Never exposed through public APIs.
 */
@Entity
@Table(name = "inquiry_notes")
public class InquiryNote {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "inquiry_id", nullable = false, updatable = false)
	private UUID inquiryId;

	@Column(name = "admin_user_id", updatable = false)
	private UUID adminUserId;

	@Column(name = "note", nullable = false, columnDefinition = "TEXT")
	private String note;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected InquiryNote() {
	}

	public InquiryNote(UUID id, UUID inquiryId, UUID adminUserId, String note) {
		this.id = id;
		this.inquiryId = inquiryId;
		this.adminUserId = adminUserId;
		this.note = note;
	}

	@PrePersist
	void onCreate() {
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		this.createdAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getInquiryId() {
		return inquiryId;
	}

	public UUID getAdminUserId() {
		return adminUserId;
	}

	public String getNote() {
		return note;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
