package com.SalanoManagementSystem.salon_management.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.SalanoManagementSystem.salon_management.Model.Stylist;

public interface StylistRepository extends JpaRepository<Stylist, UUID> {
	boolean existsByNameIgnoreCase(String name);
}
