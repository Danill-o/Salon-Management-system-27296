package com.SalanoManagementSystem.salon_management.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import com.SalanoManagementSystem.salon_management.Model.Appointment;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select appointment from Appointment appointment where appointment.id = :id")
	Optional<Appointment> findByIdForPayment(@Param("id") UUID id);

	List<Appointment> findByDateAndStylist_IdAndStatusNot(LocalDate date, UUID stylistId, String status);
	List<Appointment> findByCustomer_Id(UUID customerId);
	List<Appointment> findByStylist_Id(UUID stylistId);
	boolean existsByService_Id(UUID serviceId);
	boolean existsByStylist_IdAndStatusIn(UUID stylistId, List<String> statuses);
}
