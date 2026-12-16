package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.util.List;
import java.util.UUID;

import com.SalanoManagementSystem.salon_management.Model.Stylist;

public record StaffAssignmentResponse(
		UUID staffId,
		String staffName,
		String specialty,
		String phone,
		String avatar,
		Double rating,
		boolean active,
		String accountEmail,
		List<AssignedServiceResponse> services) {

	public static StaffAssignmentResponse from(Stylist stylist, String accountEmail, List<AssignedServiceResponse> services) {
		return new StaffAssignmentResponse(
				stylist.getId(),
				stylist.getName(),
				stylist.getSpecialty(),
				stylist.getPhone(),
				stylist.getAvatar(),
				stylist.getRating(),
				stylist.isActive(),
				accountEmail,
				services);
	}
}
