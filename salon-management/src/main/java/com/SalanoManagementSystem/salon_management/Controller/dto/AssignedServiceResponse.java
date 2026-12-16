package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Model.StaffServiceAssignment;

public record AssignedServiceResponse(
		UUID id,
		String name,
		String category,
		BigDecimal price,
		Integer duration,
		String description,
		String image,
		boolean available,
		Instant assignedAt) {

	public static AssignedServiceResponse from(StaffServiceAssignment assignment) {
		SalonService service = assignment.getService();
		return new AssignedServiceResponse(
				service.getId(),
				service.getName(),
				service.getCategory(),
				service.getPrice(),
				service.getDuration(),
				service.getDescription(),
				service.getImage(),
				service.isAvailable(),
				assignment.getCreatedAt());
	}
}
