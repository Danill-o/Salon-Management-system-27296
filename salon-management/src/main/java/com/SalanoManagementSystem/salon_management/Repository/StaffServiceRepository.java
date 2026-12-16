package com.SalanoManagementSystem.salon_management.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.SalanoManagementSystem.salon_management.Model.StaffServiceAssignment;
import com.SalanoManagementSystem.salon_management.Model.Stylist;

public interface StaffServiceRepository extends JpaRepository<StaffServiceAssignment, UUID> {
	@Query("select a from StaffServiceAssignment a join fetch a.service join fetch a.staff order by a.staff.name asc, a.service.name asc")
	List<StaffServiceAssignment> findAllWithStaffAndService();

	@Query("select a from StaffServiceAssignment a join fetch a.service join fetch a.staff where a.staff.id = :staffId order by a.service.name asc")
	List<StaffServiceAssignment> findByStaffIdWithService(@Param("staffId") UUID staffId);

	@Query("select a.staff from StaffServiceAssignment a where a.service.id = :serviceId and a.staff.active = true order by a.staff.name asc")
	List<Stylist> findActiveStylistsByServiceId(@Param("serviceId") UUID serviceId);

	Optional<StaffServiceAssignment> findByStaff_IdAndService_Id(UUID staffId, UUID serviceId);

	boolean existsByStaff_IdAndService_Id(UUID staffId, UUID serviceId);

	void deleteByStaff_IdAndService_Id(UUID staffId, UUID serviceId);

	void deleteByStaff_Id(UUID staffId);

	void deleteByService_Id(UUID serviceId);
}
