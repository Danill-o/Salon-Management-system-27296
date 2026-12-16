package com.SalanoManagementSystem.salon_management.Controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.SalanoManagementSystem.salon_management.Controller.dto.StaffAccountRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.StaffAssignmentResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.StylistRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.StylistResponse;
import com.SalanoManagementSystem.salon_management.Model.Stylist;
import com.SalanoManagementSystem.salon_management.Service.CatalogService;
import com.SalanoManagementSystem.salon_management.Service.StaffServiceAssignmentService;

@RestController
@RequestMapping("/api/v1/stylists")
public class StylistController {
	private final CatalogService catalogService;
	private final StaffServiceAssignmentService assignmentService;

	public StylistController(CatalogService catalogService, StaffServiceAssignmentService assignmentService) {
		this.catalogService = catalogService;
		this.assignmentService = assignmentService;
	}

	@GetMapping
	public List<StylistResponse> getStylists(@RequestParam(required = false) UUID serviceId) {
		return assignmentService.getStylistResponses(serviceId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Stylist createStylist(@Valid @RequestBody StylistRequest request) {
		return catalogService.createStylist(request);
	}

	@PutMapping("/{id}")
	public Stylist updateStylist(@PathVariable UUID id, @Valid @RequestBody StylistRequest request) {
		return catalogService.updateStylist(id, request);
	}

	@PutMapping("/{id}/account")
	public StaffAssignmentResponse upsertStaffAccount(@PathVariable UUID id, @Valid @RequestBody StaffAccountRequest request) {
		return assignmentService.upsertStaffAccount(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteStylist(@PathVariable UUID id) {
		catalogService.deleteStylist(id);
	}
}
