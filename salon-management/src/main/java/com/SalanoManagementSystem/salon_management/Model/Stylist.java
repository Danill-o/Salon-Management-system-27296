package com.SalanoManagementSystem.salon_management.Model;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "stylists")
public class Stylist {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@NotBlank
	@Size(max = 80)
	@Column(nullable = false, length = 80, unique = true)
	private String name;

	@Size(max = 100)
	@Column(length = 100)
	private String specialty = "";

	@Size(max = 24)
	@Column(length = 24)
	private String phone = "";

	@Size(max = 500)
	@Column(length = 500)
	private String bio = "";

	@Size(max = 500)
	@Column(length = 500)
	private String avatar = "";

	@DecimalMin("0.0")
	@DecimalMax("5.0")
	@Column(nullable = false)
	private Double rating = 4.8;

	@Column(nullable = false)
	private boolean active = true;

	protected Stylist() {
	}

	public Stylist(String name, String specialty, String phone, String bio, String avatar, Double rating, boolean active) {
		this.name = name;
		this.specialty = specialty;
		this.phone = phone;
		this.bio = bio;
		this.avatar = avatar;
		this.rating = rating;
		this.active = active;
	}

	public UUID getId() { return id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getSpecialty() { return specialty; }
	public void setSpecialty(String specialty) { this.specialty = specialty; }
	public String getPhone() { return phone; }
	public void setPhone(String phone) { this.phone = phone; }
	public String getBio() { return bio; }
	public void setBio(String bio) { this.bio = bio; }
	public String getAvatar() { return avatar; }
	public void setAvatar(String avatar) { this.avatar = avatar; }
	public Double getRating() { return rating; }
	public void setRating(Double rating) { this.rating = rating; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
}
