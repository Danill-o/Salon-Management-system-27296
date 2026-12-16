package com.SalanoManagementSystem.salon_management.Controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.SalanoManagementSystem.salon_management.Controller.dto.AssignServicesRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.ReplaceStaffServicesRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.StaffAssignmentResponse;
import com.SalanoManagementSystem.salon_management.Service.StaffServiceAssignmentService;

@RestController
@RequestMapping("/api/v1/staff")
public class StaffServiceController {
	private final StaffServiceAssignmentService assignmentService;

	public StaffServiceController(StaffServiceAssignmentService assignmentService) {
		this.assignmentService = assignmentService;
	}

	@GetMapping("/assignments")
	public List<StaffAssignmentResponse> getAllStaffAssignments() {
		return assignmentService.getAllStaffAssignments();
	}

	@GetMapping("/{staffId}/services")
	public StaffAssignmentResponse getStaffServices(@PathVariable UUID staffId) {
		return assignmentService.getStaffAssignments(staffId);
	}

	@PostMapping("/{staffId}/services")
	@ResponseStatus(HttpStatus.CREATED)
	public StaffAssignmentResponse assignServices(
			@PathVariable UUID staffId,
			@Valid @RequestBody AssignServicesRequest request) {
		return assignmentService.assignServices(staffId, request.serviceIds());
	}

	@PutMapping("/{staffId}/services")
	public StaffAssignmentResponse replaceStaffServices(
			@PathVariable UUID staffId,
			@Valid @RequestBody ReplaceStaffServicesRequest request) {
		return assignmentService.replaceServices(staffId, request.serviceIds());
	}

	@DeleteMapping("/{staffId}/services/{serviceId}")
	public StaffAssignmentResponse removeServiceAssignment(
			@PathVariable UUID staffId,
			@PathVariable UUID serviceId) {
		return assignmentService.removeServiceAssignment(staffId, serviceId);
	}

	@GetMapping("/me/services")
	public StaffAssignmentResponse getMyServices(Authentication authentication) {
		return assignmentService.getMyAssignedServices(authentication.getName());
	}
}
