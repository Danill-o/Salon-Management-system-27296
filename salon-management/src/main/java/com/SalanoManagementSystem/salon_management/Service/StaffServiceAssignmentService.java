package com.SalanoManagementSystem.salon_management.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.SalanoManagementSystem.salon_management.Controller.dto.AssignedServiceResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.StaffAccountRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.StaffAssignmentResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.StylistResponse;
import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Model.StaffServiceAssignment;
import com.SalanoManagementSystem.salon_management.Model.Stylist;
import com.SalanoManagementSystem.salon_management.Model.UserAccount;
import com.SalanoManagementSystem.salon_management.Model.UserAccount.Role;
import com.SalanoManagementSystem.salon_management.Repository.SalonServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StaffServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StylistRepository;
import com.SalanoManagementSystem.salon_management.Repository.UserAccountRepository;

@Service
public class StaffServiceAssignmentService {
	private final StaffServiceRepository staffServiceRepository;
	private final StylistRepository stylistRepository;
	private final SalonServiceRepository salonServiceRepository;
	private final UserAccountRepository accountRepository;
	private final PasswordEncoder passwordEncoder;

	public StaffServiceAssignmentService(
			StaffServiceRepository staffServiceRepository,
			StylistRepository stylistRepository,
			SalonServiceRepository salonServiceRepository,
			UserAccountRepository accountRepository,
			PasswordEncoder passwordEncoder) {
		this.staffServiceRepository = staffServiceRepository;
		this.stylistRepository = stylistRepository;
		this.salonServiceRepository = salonServiceRepository;
		this.accountRepository = accountRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public List<StaffAssignmentResponse> getAllStaffAssignments() {
		List<Stylist> stylists = stylistRepository.findAll().stream()
				.sorted(Comparator.comparing(Stylist::getName, String.CASE_INSENSITIVE_ORDER))
				.toList();
		Map<UUID, List<AssignedServiceResponse>> byStaff = new LinkedHashMap<>();
		for (StaffServiceAssignment assignment : staffServiceRepository.findAllWithStaffAndService()) {
			byStaff.computeIfAbsent(assignment.getStaff().getId(), ignored -> new ArrayList<>())
					.add(AssignedServiceResponse.from(assignment));
		}
		Map<UUID, String> emailByStylist = new LinkedHashMap<>();
		for (UserAccount account : accountRepository.findByStylistIsNotNull()) {
			if (account.getStylist() != null) {
				emailByStylist.put(account.getStylist().getId(), account.getEmail());
			}
		}
		return stylists.stream()
				.map(stylist -> StaffAssignmentResponse.from(
						stylist,
						emailByStylist.get(stylist.getId()),
						byStaff.getOrDefault(stylist.getId(), List.of())))
				.toList();
	}

	@Transactional(readOnly = true)
	public StaffAssignmentResponse getStaffAssignments(UUID staffId) {
		Stylist stylist = findStylist(staffId);
		List<AssignedServiceResponse> assigned = staffServiceRepository.findByStaffIdWithService(staffId).stream()
				.map(AssignedServiceResponse::from)
				.toList();
		String accountEmail = accountRepository.findByStylist_Id(staffId).map(UserAccount::getEmail).orElse(null);
		return StaffAssignmentResponse.from(stylist, accountEmail, assigned);
	}

	@Transactional
	public StaffAssignmentResponse assignServices(UUID staffId, List<UUID> requestedIds) {
		Stylist stylist = findStylist(staffId);
		Set<UUID> uniqueIds = deduplicateServiceIds(requestedIds);
		if (uniqueIds.isEmpty()) {
			throw new IllegalArgumentException("Select at least one service to assign.");
		}
		List<SalonService> services = resolveServices(uniqueIds);
		Set<UUID> alreadyAssigned = staffServiceRepository.findByStaffIdWithService(staffId).stream()
				.map(assignment -> assignment.getService().getId())
				.collect(java.util.stream.Collectors.toSet());

		List<StaffServiceAssignment> toCreate = new ArrayList<>();
		for (SalonService service : services) {
			if (alreadyAssigned.contains(service.getId())) {
				throw new IllegalStateException("Service '" + service.getName() + "' is already assigned to " + stylist.getName() + ".");
			}
			toCreate.add(new StaffServiceAssignment(stylist, service));
		}
		staffServiceRepository.saveAll(toCreate);
		return getStaffAssignments(staffId);
	}

	@Transactional
	public StaffAssignmentResponse replaceServices(UUID staffId, List<UUID> requestedIds) {
		Stylist stylist = findStylist(staffId);
		Set<UUID> targetIds = deduplicateServiceIds(requestedIds);
		List<SalonService> targetServices = targetIds.isEmpty() ? List.of() : resolveServices(targetIds);

		List<StaffServiceAssignment> current = staffServiceRepository.findByStaffIdWithService(staffId);
		List<StaffServiceAssignment> toRemove = current.stream()
				.filter(assignment -> !targetIds.contains(assignment.getService().getId()))
				.toList();
		if (!toRemove.isEmpty()) {
			staffServiceRepository.deleteAllInBatch(toRemove);
			staffServiceRepository.flush();
		}

		Set<UUID> remainingIds = current.stream()
				.filter(assignment -> targetIds.contains(assignment.getService().getId()))
				.map(assignment -> assignment.getService().getId())
				.collect(java.util.stream.Collectors.toSet());

		List<StaffServiceAssignment> toAdd = targetServices.stream()
				.filter(service -> !remainingIds.contains(service.getId()))
				.map(service -> new StaffServiceAssignment(stylist, service))
				.toList();
		if (!toAdd.isEmpty()) {
			staffServiceRepository.saveAll(toAdd);
		}
		return getStaffAssignments(staffId);
	}

	@Transactional
	public StaffAssignmentResponse removeServiceAssignment(UUID staffId, UUID serviceId) {
		findStylist(staffId);
		if (!salonServiceRepository.existsById(serviceId)) {
			throw new EntityNotFoundException("Salon service was not found.");
		}
		StaffServiceAssignment assignment = staffServiceRepository.findByStaff_IdAndService_Id(staffId, serviceId)
				.orElseThrow(() -> new EntityNotFoundException("Service assignment was not found."));
		staffServiceRepository.delete(assignment);
		staffServiceRepository.flush();
		return getStaffAssignments(staffId);
	}

	@Transactional(readOnly = true)
	public StaffAssignmentResponse getMyAssignedServices(String accountId) {
		UUID parsedAccountId;
		try {
			parsedAccountId = UUID.fromString(accountId);
		} catch (IllegalArgumentException ex) {
			throw new AccessDeniedException("Authenticated staff identity is invalid.");
		}
		UserAccount account = accountRepository.findById(parsedAccountId)
				.orElseThrow(() -> new EntityNotFoundException("Staff user account was not found."));
		if (account.getRole() != Role.STYLIST || account.getStylist() == null) {
			throw new AccessDeniedException("Only linked staff accounts can view assigned services.");
		}
		return getStaffAssignments(account.getStylist().getId());
	}

	@Transactional(readOnly = true)
	public List<StylistResponse> getStylistResponses(UUID serviceId) {
		if (serviceId != null) {
			return getActiveStylistsForService(serviceId);
		}
		Map<UUID, List<UUID>> assignedByStaff = new LinkedHashMap<>();
		for (StaffServiceAssignment assignment : staffServiceRepository.findAllWithStaffAndService()) {
			assignedByStaff.computeIfAbsent(assignment.getStaff().getId(), ignored -> new ArrayList<>())
					.add(assignment.getService().getId());
		}
		return stylistRepository.findAll().stream()
				.map(stylist -> StylistResponse.from(stylist, assignedByStaff.getOrDefault(stylist.getId(), List.of())))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<StylistResponse> getActiveStylistsForService(UUID serviceId) {
		if (!salonServiceRepository.existsById(serviceId)) {
			throw new EntityNotFoundException("Salon service was not found.");
		}
		return staffServiceRepository.findActiveStylistsByServiceId(serviceId).stream()
				.map(stylist -> StylistResponse.from(
						stylist,
						staffServiceRepository.findByStaffIdWithService(stylist.getId()).stream()
								.map(assignment -> assignment.getService().getId())
								.toList()))
				.toList();
	}

	@Transactional
	public StaffAssignmentResponse upsertStaffAccount(UUID staffId, StaffAccountRequest request) {
		Stylist stylist = findStylist(staffId);
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalArgumentException("Password must be at most 72 bytes.");
		}

		UserAccount conflictingByEmail = accountRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
		UserAccount existingForStylist = accountRepository.findByStylist_Id(staffId).orElse(null);

		if (conflictingByEmail != null && (existingForStylist == null || !conflictingByEmail.getId().equals(existingForStylist.getId()))) {
			throw new IllegalStateException("An account with this email already exists.");
		}

		String encodedPassword = passwordEncoder.encode(request.password());
		if (existingForStylist != null) {
			existingForStylist.setEmail(normalizedEmail);
			existingForStylist.setPasswordHash(encodedPassword);
			accountRepository.save(existingForStylist);
		} else {
			accountRepository.save(new UserAccount(normalizedEmail, encodedPassword, Role.STYLIST, null, stylist));
		}
		return getStaffAssignments(staffId);
	}

	private Stylist findStylist(UUID staffId) {
		return stylistRepository.findById(staffId)
				.orElseThrow(() -> new EntityNotFoundException("Staff member was not found."));
	}

	private Set<UUID> deduplicateServiceIds(List<UUID> requestedIds) {
		if (requestedIds == null) return Set.of();
		Set<UUID> unique = new LinkedHashSet<>();
		for (UUID id : requestedIds) {
			if (id == null) throw new IllegalArgumentException("Service ID cannot be null.");
			unique.add(id);
		}
		return unique;
	}

	private List<SalonService> resolveServices(Set<UUID> serviceIds) {
		List<SalonService> found = salonServiceRepository.findAllById(serviceIds);
		if (found.size() != serviceIds.size()) {
			Set<UUID> foundIds = found.stream().map(SalonService::getId).collect(java.util.stream.Collectors.toSet());
			List<UUID> missing = serviceIds.stream().filter(id -> !foundIds.contains(id)).toList();
			throw new EntityNotFoundException("Salon service not found for ID(s): " + missing);
		}
		Map<UUID, SalonService> byId = new LinkedHashMap<>();
		for (SalonService service : found) {
			byId.put(service.getId(), service);
		}
		return serviceIds.stream().map(byId::get).toList();
	}
}
