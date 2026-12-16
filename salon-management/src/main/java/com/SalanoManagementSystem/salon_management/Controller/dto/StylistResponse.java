package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.util.List;
import java.util.UUID;

import com.SalanoManagementSystem.salon_management.Model.Stylist;

public record StylistResponse(
		UUID id,
		String name,
		String specialty,
		String phone,
		String bio,
		String avatar,
		Double rating,
		boolean active,
		List<UUID> assignedServices) {

	public static StylistResponse from(Stylist stylist, List<UUID> assignedServices) {
		return new StylistResponse(
				stylist.getId(),
				stylist.getName(),
				stylist.getSpecialty(),
				stylist.getPhone(),
				stylist.getBio(),
				stylist.getAvatar(),
				stylist.getRating(),
				stylist.isActive(),
				assignedServices);
	}
}
