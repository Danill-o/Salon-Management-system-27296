package com.SalanoManagementSystem.salon_management.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.SalanoManagementSystem.salon_management.Model.PaymentRecord;

public interface PaymentRepository extends JpaRepository<PaymentRecord, UUID> {
	List<PaymentRecord> findAllByStatusOrderByCreatedAtDesc(PaymentRecord.Status status);
	List<PaymentRecord> findAllByStatus(PaymentRecord.Status status);
	List<PaymentRecord> findAllByAppointment_IdAndStatus(UUID appointmentId, PaymentRecord.Status status);
}
