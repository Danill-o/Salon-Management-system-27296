package com.SalanoManagementSystem.salon_management.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.SalanoManagementSystem.salon_management.Model.SalonService;

public interface SalonServiceRepository extends JpaRepository<SalonService, UUID> {
}
