package com.SalanoManagementSystem.salon_management.Model;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "salon_services")
public class SalonService {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@NotBlank
	@Size(max = 80)
	@Column(nullable = false, length = 80)
	private String name;

	@NotBlank
	@Size(max = 60)
	@Column(nullable = false, length = 60)
	private String category;

	@DecimalMin("0.00")
	@Digits(integer = 10, fraction = 2)
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Min(15)
	@Column(nullable = false)
	private Integer duration;

	@Size(max = 300)
	@Column(length = 300)
	private String description = "";

	@Size(max = 500)
	@Column(length = 500)
	private String image = "";

	@Column(nullable = false)
	private boolean available = true;

	protected SalonService() {
	}

	public SalonService(String name, String category, BigDecimal price, Integer duration, String description, String image,
			boolean available) {
		this.name = name;
		this.category = category;
		this.price = price;
		this.duration = duration;
		this.description = description;
		this.image = image;
		this.available = available;
	}

	public UUID getId() { return id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public BigDecimal getPrice() { return price; }
	public void setPrice(BigDecimal price) { this.price = price; }
	public Integer getDuration() { return duration; }
	public void setDuration(Integer duration) { this.duration = duration; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getImage() { return image; }
	public void setImage(String image) { this.image = image; }
	public boolean isAvailable() { return available; }
	public void setAvailable(boolean available) { this.available = available; }
}
