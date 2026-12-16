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

import com.SalanoManagementSystem.salon_management.Controller.dto.CustomerRequest;
import com.SalanoManagementSystem.salon_management.Model.Customer;
import com.SalanoManagementSystem.salon_management.Service.CustomerService;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
	private final CustomerService customerService;

	public CustomerController(CustomerService customerService) {
		this.customerService = customerService;
	}

	@GetMapping
	public List<Customer> getCustomers() {
		return customerService.getCustomers();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Customer createCustomer(@Valid @RequestBody CustomerRequest request) {
		return customerService.createCustomer(request);
	}

	@PutMapping("/{id}")
	public Customer updateCustomer(@PathVariable UUID id, @Valid @RequestBody CustomerRequest request) {
		return customerService.updateCustomer(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteCustomer(@PathVariable UUID id) {
		customerService.deleteCustomer(id);
	}
}
