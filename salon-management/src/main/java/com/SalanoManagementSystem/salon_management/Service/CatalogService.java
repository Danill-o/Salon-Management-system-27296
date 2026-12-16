package com.SalanoManagementSystem.salon_management.Service;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.SalanoManagementSystem.salon_management.Controller.dto.ServiceRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.StylistRequest;
import com.SalanoManagementSystem.salon_management.Model.Appointment;
import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Model.Stylist;
import com.SalanoManagementSystem.salon_management.Repository.AppointmentRepository;
import com.SalanoManagementSystem.salon_management.Repository.SalonServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StaffServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StylistRepository;
import com.SalanoManagementSystem.salon_management.Repository.UserAccountRepository;

@Service
public class CatalogService {
	private final SalonServiceRepository serviceRepository;
	private final StylistRepository stylistRepository;
	private final AppointmentRepository appointmentRepository;
	private final StaffServiceRepository staffServiceRepository;
	private final UserAccountRepository accountRepository;

	public CatalogService(SalonServiceRepository serviceRepository, StylistRepository stylistRepository,
			AppointmentRepository appointmentRepository, StaffServiceRepository staffServiceRepository,
			UserAccountRepository accountRepository) {
		this.serviceRepository = serviceRepository;
		this.stylistRepository = stylistRepository;
		this.appointmentRepository = appointmentRepository;
		this.staffServiceRepository = staffServiceRepository;
		this.accountRepository = accountRepository;
	}

	public List<SalonService> getServices() {
		return serviceRepository.findAll();
	}

	public SalonService createService(ServiceRequest request) {
		return serviceRepository.save(new SalonService(
				request.name().trim(), request.category().trim(), request.price(), request.duration(),
				textOrEmpty(request.description()), textOrEmpty(request.image()), request.available() == null || request.available()));
	}

	@Transactional
	public SalonService updateService(UUID id, ServiceRequest request) {
		SalonService service = serviceRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Salon service was not found."));
		service.setName(request.name().trim());
		service.setCategory(request.category().trim());
		service.setPrice(request.price());
		service.setDuration(request.duration());
		service.setDescription(textOrEmpty(request.description()));
		service.setImage(textOrEmpty(request.image()));
		service.setAvailable(request.available() == null || request.available());
		return serviceRepository.save(service);
	}

	@Transactional
	public void deleteService(UUID id) {
		SalonService service = serviceRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Salon service was not found."));
		if (appointmentRepository.existsByService_Id(id)) {
			throw new IllegalStateException("This service has appointments and cannot be deleted. Edit it instead.");
		}
		staffServiceRepository.deleteByService_Id(id);
		serviceRepository.delete(service);
	}

	public List<Stylist> getStylists() {
		return stylistRepository.findAll();
	}

	public Stylist createStylist(StylistRequest request) {
		ensureUniqueStylistName(request.name(), null);
		return stylistRepository.save(new Stylist(
				request.name().trim(), textOrEmpty(request.specialty()), textOrEmpty(request.phone()),
				textOrEmpty(request.bio()), textOrEmpty(request.avatar()), request.rating() == null ? 4.8 : request.rating(),
				request.active() == null || request.active()));
	}

	@Transactional
	public Stylist updateStylist(UUID id, StylistRequest request) {
		Stylist stylist = stylistRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Stylist was not found."));
		ensureUniqueStylistName(request.name(), id);
		stylist.setName(request.name().trim());
		stylist.setSpecialty(textOrEmpty(request.specialty()));
		stylist.setPhone(textOrEmpty(request.phone()));
		stylist.setBio(textOrEmpty(request.bio()));
		stylist.setAvatar(textOrEmpty(request.avatar()));
		stylist.setRating(request.rating() == null ? stylist.getRating() : request.rating());
		stylist.setActive(request.active() == null || request.active());
		return stylistRepository.save(stylist);
	}

	@Transactional
	public void deleteStylist(UUID id) {
		Stylist stylist = stylistRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Stylist was not found."));
		if (appointmentRepository.existsByStylist_IdAndStatusIn(id, List.of("booked", "confirmed", "in-progress"))) {
			throw new IllegalStateException("Reassign this stylist's active appointments before deleting.");
		}
		for (Appointment appointment : appointmentRepository.findByStylist_Id(id)) {
			appointment.setStylist(null);
		}
		accountRepository.findByStylist_Id(id).ifPresent(account -> account.setStylist(null));
		staffServiceRepository.deleteByStaff_Id(id);
		stylistRepository.delete(stylist);
	}

	private void ensureUniqueStylistName(String name, UUID exceptId) {
		boolean duplicate = stylistRepository.findAll().stream()
				.anyMatch(stylist -> !stylist.getId().equals(exceptId) && stylist.getName().equalsIgnoreCase(name.trim()));
		if (duplicate) throw new IllegalArgumentException("A stylist with that name already exists.");
	}

	private String textOrEmpty(String value) {
		return value == null ? "" : value.trim();
	}
}
