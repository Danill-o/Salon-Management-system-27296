package com.SalanoManagementSystem.salon_management.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.RescheduleRequest;
import com.SalanoManagementSystem.salon_management.Model.Appointment;
import com.SalanoManagementSystem.salon_management.Model.Customer;
import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Model.Stylist;
import com.SalanoManagementSystem.salon_management.Repository.AppointmentRepository;
import com.SalanoManagementSystem.salon_management.Repository.SalonServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StaffServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StylistRepository;

@Service
public class AppointmentService {
	private static final LocalTime OPEN_TIME = LocalTime.of(9, 0);
	private static final LocalTime CLOSE_TIME = LocalTime.of(18, 0);
	private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final List<String> STATUSES = List.of("booked", "confirmed", "in-progress", "completed", "cancelled");

	private final AppointmentRepository appointmentRepository;
	private final SalonServiceRepository serviceRepository;
	private final StylistRepository stylistRepository;
	private final StaffServiceRepository staffServiceRepository;
	private final CustomerService customerService;

	public AppointmentService(AppointmentRepository appointmentRepository, SalonServiceRepository serviceRepository,
			StylistRepository stylistRepository, StaffServiceRepository staffServiceRepository,
			CustomerService customerService) {
		this.appointmentRepository = appointmentRepository;
		this.serviceRepository = serviceRepository;
		this.stylistRepository = stylistRepository;
		this.staffServiceRepository = staffServiceRepository;
		this.customerService = customerService;
	}

	@Transactional(readOnly = true)
	public List<AppointmentResponse> getAppointments() {
		return appointmentRepository.findAll().stream()
				.sorted(Comparator.comparing(Appointment::getDate).thenComparing(Appointment::getTime))
				.map(AppointmentResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public AppointmentResponse getAppointment(UUID id) {
		return AppointmentResponse.from(findAppointment(id));
	}

	@Transactional(readOnly = true)
	public List<String> getAvailableTimes(UUID serviceId, UUID stylistId, LocalDate date) {
		SalonService service = serviceRepository.findById(serviceId)
				.orElseThrow(() -> new EntityNotFoundException("Salon service was not found."));
		Stylist stylist = stylistRepository.findById(stylistId)
				.orElseThrow(() -> new EntityNotFoundException("Stylist was not found."));
		if (!service.isAvailable() || !stylist.isActive() || date.isBefore(LocalDate.now())
				|| !staffServiceRepository.existsByStaff_IdAndService_Id(stylistId, serviceId)) {
			return List.of();
		}

		int duration = service.getDuration();
		LocalTime latestStart = CLOSE_TIME.minusMinutes(duration);
		List<Appointment> existing = appointmentRepository.findByDateAndStylist_IdAndStatusNot(date, stylistId, "cancelled");
		LocalTime now = LocalTime.now();
		if (OPEN_TIME.isAfter(latestStart)) return List.of();
		List<String> times = new ArrayList<>();
		for (LocalTime start = OPEN_TIME; !start.isAfter(latestStart); start = start.plusMinutes(30)) {
			if (date.equals(LocalDate.now()) && !start.isAfter(now)) continue;
			LocalTime slotStart = start;
			LocalTime end = slotStart.plusMinutes(duration);
			boolean occupied = existing.stream().anyMatch(other -> {
				LocalTime otherEnd = other.getTime().plusMinutes(other.getServiceDuration());
				return slotStart.isBefore(otherEnd) && other.getTime().isBefore(end);
			});
			if (!occupied) times.add(slotStart.format(SLOT_FORMAT));
		}
		return times;
	}

	@Transactional
	public AppointmentResponse createAppointment(AppointmentRequest request) {
		SalonService service = serviceRepository.findById(request.serviceId())
				.orElseThrow(() -> new EntityNotFoundException("Salon service was not found."));
		Stylist stylist = stylistRepository.findById(request.stylistId())
				.orElseThrow(() -> new EntityNotFoundException("Stylist was not found."));
		if (!service.isAvailable()) throw new IllegalArgumentException("This service is not currently available for booking.");
		if (!stylist.isActive()) throw new IllegalArgumentException("This stylist is not currently available for booking.");
		if (!staffServiceRepository.existsByStaff_IdAndService_Id(stylist.getId(), service.getId())) {
			throw new IllegalArgumentException("Selected stylist is not assigned to perform this service.");
		}
		if (!getAvailableTimes(service.getId(), stylist.getId(), request.date()).contains(request.time().format(SLOT_FORMAT))) {
			throw new AppointmentConflictException("That appointment time is no longer available.");
		}

		String name = request.customerName().trim();
		String phone = request.customerPhone().trim();
		Customer customer = customerService.findOrCreateForBooking(name, phone);
		Appointment appointment = new Appointment();
		appointment.setCustomer(customer);
		appointment.setService(service);
		appointment.setStylist(stylist);
		appointment.setCustomerName(name);
		appointment.setCustomerPhone(phone);
		appointment.setStylistName(stylist.getName());
		appointment.setServicePrice(service.getPrice());
		appointment.setServiceDuration(service.getDuration());
		appointment.setDate(request.date());
		appointment.setTime(request.time());
		appointment.setBranch(textOrEmpty(request.branch()));
		appointment.setPaymentMethod(request.paymentMethod() == null || request.paymentMethod().isBlank()
				? "Cash" : request.paymentMethod().trim());
		appointment.setNotes(textOrEmpty(request.notes()));
		appointment.setStatus("booked");
		return AppointmentResponse.from(appointmentRepository.save(appointment));
	}

	@Transactional
	public AppointmentResponse updateStatus(UUID id, String status) {
		if (!STATUSES.contains(status)) {
			throw new IllegalArgumentException("Status must be one of: " + String.join(", ", STATUSES) + ".");
		}
		Appointment appointment = findAppointment(id);
		appointment.setStatus(status);
		return AppointmentResponse.from(appointmentRepository.save(appointment));
	}

	@Transactional
	public AppointmentResponse reschedule(UUID id, RescheduleRequest request) {
		Appointment appointment = findAppointment(id);
		if (!List.of("booked", "confirmed").contains(appointment.getStatus())) {
			throw new IllegalArgumentException("Only booked or confirmed appointments can be rescheduled.");
		}
		Stylist stylist = stylistRepository.findById(request.stylistId())
				.orElseThrow(() -> new EntityNotFoundException("Stylist was not found."));
		if (!staffServiceRepository.existsByStaff_IdAndService_Id(stylist.getId(), appointment.getService().getId())) {
			throw new IllegalArgumentException("Selected stylist is not assigned to perform this service.");
		}
		if (!stylist.isActive()
				|| !isAvailable(appointment.getService(), stylist, request.date(), request.time(), id)) {
			throw new AppointmentConflictException("That appointment time is no longer available.");
		}
		appointment.setDate(request.date());
		appointment.setTime(request.time());
		appointment.setStylist(stylist);
		appointment.setStylistName(stylist.getName());
		return AppointmentResponse.from(appointmentRepository.save(appointment));
	}

	@Transactional
	public void deleteAppointment(UUID id) {
		appointmentRepository.delete(findAppointment(id));
	}

	private boolean isAvailable(SalonService service, Stylist stylist, LocalDate date, LocalTime time, UUID exceptId) {
		if (!service.isAvailable() || date.isBefore(LocalDate.now())) return false;
		LocalTime end = time.plusMinutes(service.getDuration());
		if (time.isBefore(OPEN_TIME) || end.isAfter(CLOSE_TIME)) return false;
		if (date.equals(LocalDate.now()) && !time.isAfter(LocalTime.now())) return false;
		return appointmentRepository.findByDateAndStylist_IdAndStatusNot(date, stylist.getId(), "cancelled").stream()
				.filter(other -> !other.getId().equals(exceptId))
				.noneMatch(other -> {
					LocalTime otherEnd = other.getTime().plusMinutes(other.getServiceDuration());
					return time.isBefore(otherEnd) && other.getTime().isBefore(end);
				});
	}

	private Appointment findAppointment(UUID id) {
		return appointmentRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Appointment was not found."));
	}

	private String textOrEmpty(String value) {
		return value == null ? "" : value.trim();
	}
}
