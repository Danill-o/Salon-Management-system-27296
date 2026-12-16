package com.SalanoManagementSystem.salon_management.Service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.SalanoManagementSystem.salon_management.Controller.dto.CustomerRequest;
import com.SalanoManagementSystem.salon_management.Model.Appointment;
import com.SalanoManagementSystem.salon_management.Model.Customer;
import com.SalanoManagementSystem.salon_management.Repository.AppointmentRepository;
import com.SalanoManagementSystem.salon_management.Repository.CustomerRepository;

@Service
public class CustomerService {
	private final CustomerRepository customerRepository;
	private final AppointmentRepository appointmentRepository;

	public CustomerService(CustomerRepository customerRepository, AppointmentRepository appointmentRepository) {
		this.customerRepository = customerRepository;
		this.appointmentRepository = appointmentRepository;
	}

	public List<Customer> getCustomers() {
		return customerRepository.findAll();
	}

	public Customer createCustomer(CustomerRequest request) {
		Customer customer = new Customer(request.name().trim(), request.phone().trim(), cleanEmail(request.email()));
		return customerRepository.save(customer);
	}

	@Transactional(readOnly = true)
	public java.util.Optional<Customer> findByPhone(String phone) {
		return customerRepository.findByPhone(phone);
	}

	@Transactional
	public Customer updateCustomer(UUID id, CustomerRequest request) {
		Customer customer = customerRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Customer was not found."));
		customer.setName(request.name().trim());
		customer.setPhone(request.phone().trim());
		customer.setEmail(cleanEmail(request.email()));
		return customerRepository.save(customer);
	}

	@Transactional
	public void deleteCustomer(UUID id) {
		Customer customer = customerRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Customer was not found."));
		for (Appointment appointment : appointmentRepository.findByCustomer_Id(id)) {
			appointment.setCustomer(null);
		}
		customerRepository.delete(customer);
	}

	@Transactional
	public Customer findOrCreateForBooking(String name, String phone) {
		return customerRepository.findByPhone(phone).map(customer -> {
			customer.setName(name);
			return customer;
		}).orElseGet(() -> customerRepository.save(new Customer(name, phone, null)));
	}

	private String cleanEmail(String email) {
		if (email == null || email.isBlank()) return null;
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
