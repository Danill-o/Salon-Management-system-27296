package com.SalanoManagementSystem.salon_management.Model;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "user_accounts")
public class UserAccount {
	public enum Role {
		CUSTOMER,
		STYLIST,
		ADMIN
	}

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true, length = 160)
	private String email;

	@Column(nullable = false, length = 100)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Role role;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "customer_id", unique = true)
	private Customer customer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "stylist_id", unique = true)
	private Stylist stylist;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected UserAccount() {
	}

	public UserAccount(String email, String passwordHash, Role role, Customer customer, Stylist stylist) {
		this.email = email;
		this.passwordHash = passwordHash;
		this.role = role;
		this.customer = customer;
		this.stylist = stylist;
	}

	@PrePersist
	void setCreatedAt() {
		if (createdAt == null) createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }
	public String getPasswordHash() { return passwordHash; }
	public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
	public Role getRole() { return role; }
	public Customer getCustomer() { return customer; }
	public Stylist getStylist() { return stylist; }
	public void setStylist(Stylist stylist) { this.stylist = stylist; }
	public Instant getCreatedAt() { return createdAt; }
}
