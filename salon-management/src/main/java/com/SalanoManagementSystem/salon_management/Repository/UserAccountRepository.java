package com.SalanoManagementSystem.salon_management.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.SalanoManagementSystem.salon_management.Model.UserAccount;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
	Optional<UserAccount> findByEmailIgnoreCase(String email);
	boolean existsByEmailIgnoreCase(String email);
	Optional<UserAccount> findByStylist_Id(UUID stylistId);
	List<UserAccount> findByStylistIsNotNull();
}
