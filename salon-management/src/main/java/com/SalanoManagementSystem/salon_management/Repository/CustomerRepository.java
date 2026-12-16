package com.SalanoManagementSystem.salon_management.Repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.SalanoManagementSystem.salon_management.Model.Customer;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
	Optional<Customer> findByPhone(String phone);
	boolean existsByPhoneAndIdNot(String phone, UUID id);
	boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
}
