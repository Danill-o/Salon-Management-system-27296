package com.SalanoManagementSystem.salon_management.Controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Size(min = 2, max = 100) String name,
		@NotBlank @Size(max = 24) String phone,
		@NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Size(min = 10, max = 72) String password) {
}
