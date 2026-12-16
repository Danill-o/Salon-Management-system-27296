package com.SalanoManagementSystem.salon_management.Model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "staff_services",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_staff_services_staff_service",
				columnNames = { "staff_id", "service_id" }))
public class StaffServiceAssignment {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "staff_id", nullable = false)
	private Stylist staff;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "service_id", nullable = false)
	private SalonService service;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected StaffServiceAssignment() {
	}

	public StaffServiceAssignment(Stylist staff, SalonService service) {
		this.staff = staff;
		this.service = service;
	}

	@PrePersist
	void onCreate() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public UUID getId() { return id; }
	public Stylist getStaff() { return staff; }
	public SalonService getService() { return service; }
	public Instant getCreatedAt() { return createdAt; }
}
