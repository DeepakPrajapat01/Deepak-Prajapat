package com.portfolio.profile.domain;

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
 * Single-owner portfolio profile entity.
 * Never expose this entity directly through API controllers.
 */
@Entity
@Table(name = "profiles")
public class Profile {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(name = "headline", nullable = false, length = 200)
	private String headline;

	@Column(name = "short_bio", nullable = false, length = 500)
	private String shortBio;

	@Column(name = "long_bio", nullable = false, columnDefinition = "TEXT")
	private String longBio;

	@Column(name = "location_display", length = 120)
	private String locationDisplay;

	@Column(name = "availability_status", nullable = false, length = 40)
	private String availabilityStatus;

	@Column(name = "availability_message", length = 255)
	private String availabilityMessage;

	@Column(name = "public_email", length = 255)
	private String publicEmail;

	@Column(name = "portrait_media_id")
	private UUID portraitMediaId;

	@Enumerated(EnumType.STRING)
	@Column(name = "portrait_mode", nullable = false, length = 20)
	private PortraitMode portraitMode = PortraitMode.STOCK;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Profile() {
	}

	public Profile(
			UUID id,
			String fullName,
			String headline,
			String shortBio,
			String longBio,
			String locationDisplay,
			String availabilityStatus,
			String availabilityMessage,
			String publicEmail) {
		this(
				id,
				fullName,
				headline,
				shortBio,
				longBio,
				locationDisplay,
				availabilityStatus,
				availabilityMessage,
				publicEmail,
				null,
				PortraitMode.STOCK);
	}

	public Profile(
			UUID id,
			String fullName,
			String headline,
			String shortBio,
			String longBio,
			String locationDisplay,
			String availabilityStatus,
			String availabilityMessage,
			String publicEmail,
			UUID portraitMediaId,
			PortraitMode portraitMode) {
		this.id = id;
		updateDetails(
				fullName,
				headline,
				shortBio,
				longBio,
				locationDisplay,
				availabilityStatus,
				availabilityMessage,
				publicEmail,
				portraitMediaId,
				portraitMode);
	}

	public void updateDetails(
			String fullName,
			String headline,
			String shortBio,
			String longBio,
			String locationDisplay,
			String availabilityStatus,
			String availabilityMessage,
			String publicEmail) {
		updateDetails(
				fullName,
				headline,
				shortBio,
				longBio,
				locationDisplay,
				availabilityStatus,
				availabilityMessage,
				publicEmail,
				this.portraitMediaId,
				this.portraitMode);
	}

	public void updateDetails(
			String fullName,
			String headline,
			String shortBio,
			String longBio,
			String locationDisplay,
			String availabilityStatus,
			String availabilityMessage,
			String publicEmail,
			UUID portraitMediaId,
			PortraitMode portraitMode) {
		this.fullName = fullName;
		this.headline = headline;
		this.shortBio = shortBio;
		this.longBio = longBio;
		this.locationDisplay = locationDisplay;
		this.availabilityStatus = availabilityStatus;
		this.availabilityMessage = availabilityMessage;
		this.publicEmail = publicEmail;
		this.portraitMediaId = portraitMediaId;
		this.portraitMode = portraitMode != null ? portraitMode : PortraitMode.STOCK;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		if (this.portraitMode == null) {
			this.portraitMode = PortraitMode.STOCK;
		}
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getFullName() {
		return fullName;
	}

	public String getHeadline() {
		return headline;
	}

	public String getShortBio() {
		return shortBio;
	}

	public String getLongBio() {
		return longBio;
	}

	public String getLocationDisplay() {
		return locationDisplay;
	}

	public String getAvailabilityStatus() {
		return availabilityStatus;
	}

	public String getAvailabilityMessage() {
		return availabilityMessage;
	}

	public String getPublicEmail() {
		return publicEmail;
	}

	public UUID getPortraitMediaId() {
		return portraitMediaId;
	}

	public PortraitMode getPortraitMode() {
		return portraitMode;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
