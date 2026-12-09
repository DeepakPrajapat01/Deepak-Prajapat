package com.portfolio.inquiries.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Publicly submitted contact inquiry entity aligned with DATA_MODEL.md.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "inquiries")
public class Inquiry {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "email", nullable = false, length = 255)
	private String email;

	@Column(name = "company", length = 160)
	private String company;

	@Enumerated(EnumType.STRING)
	@Column(name = "inquiry_type", nullable = false, length = 30)
	private InquiryType inquiryType;

	@Column(name = "subject", nullable = false, length = 200)
	private String subject;

	@Column(name = "message", nullable = false, columnDefinition = "TEXT")
	private String message;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 30)
	private InquiryStatus status = InquiryStatus.NEW;

	@Enumerated(EnumType.STRING)
	@Column(name = "priority", nullable = false, length = 20)
	private InquiryPriority priority = InquiryPriority.NORMAL;

	@Column(name = "submitted_at", nullable = false, updatable = false)
	private Instant submittedAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Inquiry() {
	}

	public Inquiry(
			UUID id,
			String name,
			String email,
			String company,
			InquiryType inquiryType,
			String subject,
			String message) {
		this.id = id;
		this.name = name;
		this.email = email;
		this.company = company;
		this.inquiryType = inquiryType;
		this.subject = subject;
		this.message = message;
		this.status = InquiryStatus.NEW;
		this.priority = InquiryPriority.NORMAL;
	}

	public void updateStatus(InquiryStatus status) {
		this.status = status;
	}

	public void updatePriority(InquiryPriority priority) {
		this.priority = priority;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		if (this.status == null) {
			this.status = InquiryStatus.NEW;
		}
		if (this.priority == null) {
			this.priority = InquiryPriority.NORMAL;
		}
		this.submittedAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}

	public String getCompany() {
		return company;
	}

	public InquiryType getInquiryType() {
		return inquiryType;
	}

	public String getSubject() {
		return subject;
	}

	public String getMessage() {
		return message;
	}

	public InquiryStatus getStatus() {
		return status;
	}

	public InquiryPriority getPriority() {
		return priority;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
