package com.SalanoManagementSystem.salon_management.Controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
		@NotBlank @Size(max = 100) String name,
		@NotBlank @Size(max = 24) String phone,
		@Email @Size(max = 160) String email) {
}
