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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.SalanoManagementSystem.salon_management.Controller.dto.ServiceRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.StylistResponse;
import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Service.CatalogService;
import com.SalanoManagementSystem.salon_management.Service.StaffServiceAssignmentService;

@RestController
@RequestMapping("/api/v1/services")
public class ServiceController {
	private final CatalogService catalogService;
	private final StaffServiceAssignmentService assignmentService;

	public ServiceController(CatalogService catalogService, StaffServiceAssignmentService assignmentService) {
		this.catalogService = catalogService;
		this.assignmentService = assignmentService;
	}

	@GetMapping
	public List<SalonService> getServices() {
		return catalogService.getServices();
	}

	@GetMapping("/{serviceId}/stylists")
	public List<StylistResponse> getStylistsForService(@PathVariable UUID serviceId) {
		return assignmentService.getActiveStylistsForService(serviceId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public SalonService createService(@Valid @RequestBody ServiceRequest request) {
		return catalogService.createService(request);
	}

	@PutMapping("/{id}")
	public SalonService updateService(@PathVariable UUID id, @Valid @RequestBody ServiceRequest request) {
		return catalogService.updateService(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteService(@PathVariable UUID id) {
		catalogService.deleteService(id);
	}
}
