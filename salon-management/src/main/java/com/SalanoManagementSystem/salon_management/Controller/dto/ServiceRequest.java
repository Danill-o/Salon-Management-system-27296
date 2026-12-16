package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ServiceRequest(
		@NotBlank @Size(max = 80) String name,
		@NotBlank @Size(max = 60) String category,
		@NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
		@NotNull @Min(15) Integer duration,
		@Size(max = 300) String description,
		@Size(max = 500) String image,
		Boolean available) {
}
