package com.SalanoManagementSystem.salon_management.Controller.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StylistRequest(
		@NotBlank @Size(max = 80) String name,
		@Size(max = 100) String specialty,
		@Size(max = 24) String phone,
		@Size(max = 500) String bio,
		@Size(max = 500) String avatar,
		@DecimalMin("0.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 2) Double rating,
		Boolean active) {
}
