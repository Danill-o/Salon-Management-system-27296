package com.SalanoManagementSystem.salon_management.Model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "appointments")
public class Appointment {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "customer_id")
	private Customer customer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "service_id", nullable = false)
	private SalonService service;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "stylist_id")
	private Stylist stylist;

	@Column(nullable = false, length = 100)
	private String customerName;

	@Column(nullable = false, length = 24)
	private String customerPhone;

	@Column(nullable = false, length = 80)
	private String stylistName;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal servicePrice;

	@Column(nullable = false)
	private Integer serviceDuration;

	@Column(nullable = false)
	private LocalDate date;

	@Column(nullable = false)
	private LocalTime time;

	@Column(length = 100)
	private String branch = "";

	@Column(length = 50)
	private String paymentMethod = "Cash";

	@Column(length = 300)
	private String notes = "";

	@Column(nullable = false, length = 20)
	private String status = "booked";

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	public Appointment() {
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
	public Customer getCustomer() { return customer; }
	public void setCustomer(Customer customer) { this.customer = customer; }
	public SalonService getService() { return service; }
	public void setService(SalonService service) { this.service = service; }
	public Stylist getStylist() { return stylist; }
	public void setStylist(Stylist stylist) { this.stylist = stylist; }
	public String getCustomerName() { return customerName; }
	public void setCustomerName(String customerName) { this.customerName = customerName; }
	public String getCustomerPhone() { return customerPhone; }
	public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
	public String getStylistName() { return stylistName; }
	public void setStylistName(String stylistName) { this.stylistName = stylistName; }
	public BigDecimal getServicePrice() { return servicePrice; }
	public void setServicePrice(BigDecimal servicePrice) { this.servicePrice = servicePrice; }
	public Integer getServiceDuration() { return serviceDuration; }
	public void setServiceDuration(Integer serviceDuration) { this.serviceDuration = serviceDuration; }
	public LocalDate getDate() { return date; }
	public void setDate(LocalDate date) { this.date = date; }
	public LocalTime getTime() { return time; }
	public void setTime(LocalTime time) { this.time = time; }
	public String getBranch() { return branch; }
	public void setBranch(String branch) { this.branch = branch; }
	public String getPaymentMethod() { return paymentMethod; }
	public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
