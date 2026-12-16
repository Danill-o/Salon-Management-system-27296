package com.SalanoManagementSystem.salon_management.Model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class PaymentRecord {
	public enum Provider {
		MTN_MOMO,
		AIRTEL_MONEY
	}

	public enum Status {
		PENDING,
		SUCCESSFUL,
		DEMO_SUCCESSFUL,
		FAILED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "appointment_id", nullable = false)
	private Appointment appointment;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Provider provider;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Status status = Status.PENDING;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(nullable = false, length = 3)
	private String currency = "RWF";

	@Column(nullable = false, length = 24)
	private String payerPhone;

	@Column(nullable = false, unique = true, length = 36)
	private String providerReference;

	@Column(nullable = false, unique = true, length = 64)
	private String accessTokenHash;

	@Column(length = 300)
	private String failureReason = "";

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	public PaymentRecord() {
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public Appointment getAppointment() { return appointment; }
	public void setAppointment(Appointment appointment) { this.appointment = appointment; }
	public Provider getProvider() { return provider; }
	public void setProvider(Provider provider) { this.provider = provider; }
	public Status getStatus() { return status; }
	public void setStatus(Status status) { this.status = status; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public String getPayerPhone() { return payerPhone; }
	public void setPayerPhone(String payerPhone) { this.payerPhone = payerPhone; }
	public String getProviderReference() { return providerReference; }
	public void setProviderReference(String providerReference) { this.providerReference = providerReference; }
	public String getAccessTokenHash() { return accessTokenHash; }
	public void setAccessTokenHash(String accessTokenHash) { this.accessTokenHash = accessTokenHash; }
	public String getFailureReason() { return failureReason; }
	public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
