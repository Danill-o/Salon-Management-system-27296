import axios from "axios";
import { KEYS, readJson, readList, saveJson, writeJson } from "./storage.js";

const API_BASE = (process.env.REACT_APP_API_URL || "http://localhost:8081/api/v1").replace(/\/+$/, "");

export async function apiRequest(path, options = {}) {
  const { body, method = "GET", headers: requestHeaders, ...config } = options;
  const headers = new Headers(requestHeaders || {});
  const auth = readJson(KEYS.authToken, null);
  if (auth?.accessToken && auth.expiresAt > Date.now()) {
    headers.set("Authorization", `Bearer ${auth.accessToken}`);
  }
  if (body !== undefined) headers.set("Content-Type", "application/json");

  let response;
  try {
    response = await axios.request({
      ...config,
      url: `${API_BASE}${path}`,
      method,
      data: body,
      headers
    });
  } catch (error) {
    if (!axios.isAxiosError(error)) throw error;
    if (!error.response) {
      throw new Error("Cannot reach the salon API. Start the backend and try again.");
    }

    const payload = error.response.data;
    const details = payload?.details ? Object.values(payload.details).join(" ") : "";
    const requestError = new Error([
      payload?.message || `Request failed (${error.response.status}).`,
      details
    ].filter(Boolean).join(" "));
    requestError.status = error.response.status;
    throw requestError;
  }

  if (response.status === 204) return null;
  return response.data;
}

function localCustomerFor(appointment, accounts) {
  const phone = String(appointment.phone || "").replace(/\D/g, "");
  return accounts.find(customer => String(customer.phone || "").replace(/\D/g, "") === phone)?.id;
}

function preserveStylistMetadata(remoteStylists) {
  const localStylists = readList(KEYS.staff);
  return remoteStylists.map(stylist => {
    const existing = localStylists.find(person => person.id === stylist.id || person.name?.toLowerCase() === stylist.name?.toLowerCase());
    return {
      ...existing,
      ...stylist,
      assignedServices: Array.isArray(stylist.assignedServices) ? stylist.assignedServices : existing?.assignedServices,
      availability: existing?.availability,
      commissionRate: existing?.commissionRate || 0,
      permissions: existing?.permissions,
      pinHash: existing?.pinHash,
      pinSalt: existing?.pinSalt
    };
  });
}

export async function syncBackendData() {
  const [services, stylists] = await Promise.all([apiRequest("/services"), apiRequest("/stylists")]);
  const user = readJson(KEYS.session, null);
  let appointments = null;
  let customers = null;
  let payments = null;
  if (user?.role === "ADMIN") {
    [appointments, customers, payments] = await Promise.all([
      apiRequest("/appointments"), apiRequest("/customers"), apiRequest("/payments")
    ]);
  } else if (user?.role === "STYLIST") {
    appointments = await apiRequest("/appointments");
  }
  const accounts = readList(KEYS.users);
  saveJson(KEYS.services, services);
  saveJson(KEYS.staff, preserveStylistMetadata(stylists));
  if (appointments) {
    saveJson(KEYS.appointments, appointments.map(appointment => ({
      ...appointment,
      localCustomerId: localCustomerFor(appointment, accounts)
    })));
  }
  if (customers) {
    const localCustomers = readList(KEYS.adminCustomers);
    const remoteCustomers = customers.map(customer => ({ ...customer, source: "backend" }));
    const knownPhones = new Set(remoteCustomers.map(customer => String(customer.phone || "").replace(/\D/g, "")));
    saveJson(KEYS.adminCustomers, [
      ...remoteCustomers,
      ...localCustomers.filter(customer => !knownPhones.has(String(customer.phone || "").replace(/\D/g, "")))
    ]);
  }
  if (payments) cacheBackendPayments(payments);
}

export function storeAuthResponse(response) {
  const user = {
    id: response.customerId || response.id,
    accountId: response.id,
    customerId: response.customerId || null,
    stylistId: response.stylistId || null,
    role: response.role,
    name: response.name,
    phone: response.phone,
    email: response.email,
    expiresAt: response.expiresAt
  };
  writeJson(KEYS.authToken, { accessToken: response.accessToken, expiresAt: new Date(response.expiresAt).getTime() });
  saveJson(KEYS.session, user);
  if (response.role === "CUSTOMER") {
    const users = readList(KEYS.users).filter(existing => existing.id !== user.id);
    saveJson(KEYS.users, [...users, user]);
  }
  return user;
}

export function clearAuthSession() {
  localStorage.removeItem(KEYS.authToken);
  localStorage.removeItem(KEYS.session);
}

function cacheBackendPayments(payments) {
  const localPayments = readList(KEYS.payments);
  const remotePayments = payments.map(payment => ({ ...payment, manual: false }));
  const remoteIds = new Set(remotePayments.map(payment => payment.id));
  const mergedPayments = [
    ...remotePayments,
    ...localPayments.filter(payment => payment.manual && !remoteIds.has(payment.id))
  ];
  if (JSON.stringify(mergedPayments) !== JSON.stringify(localPayments)) {
    saveJson(KEYS.payments, mergedPayments);
  }

  const appointmentStatuses = new Map(
    remotePayments.map(payment => [payment.appointmentId, payment.appointmentStatus])
  );
  const appointments = readList(KEYS.appointments);
  const updatedAppointments = appointments.map(appointment => {
    const status = appointmentStatuses.get(appointment.id);
    return status && status !== appointment.status ? { ...appointment, status } : appointment;
  });
  if (JSON.stringify(updatedAppointments) !== JSON.stringify(appointments)) {
    saveJson(KEYS.appointments, updatedAppointments);
  }
}

export async function syncBackendPayments() {
  cacheBackendPayments(await apiRequest("/payments"));
}

export const isBackendId = value =>
  typeof value === "string" && /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(value);

export function cacheAppointment(appointment, localCustomerId) {
  const appointments = readList(KEYS.appointments);
  const cached = { ...appointment, localCustomerId: localCustomerId || appointment.localCustomerId };
  const index = appointments.findIndex(item => item.id === cached.id);
  if (index === -1) appointments.push(cached);
  else appointments[index] = { ...appointments[index], ...cached };
  saveJson(KEYS.appointments, appointments);
  return cached;
}

export async function beginPayment({ appointmentId, method, phone }) {
  return apiRequest("/payments", {
    method: "POST",
    body: JSON.stringify({ appointmentId, method, phone })
  });
}

export async function getPaymentMode() {
  return apiRequest("/payments/mode");
}

export async function getPaymentStatus(paymentId, accessToken) {
  return apiRequest(`/payments/${encodeURIComponent(paymentId)}`, {
    headers: { "X-Payment-Token": accessToken }
  });
}

export function cachePayment(payment) {
  if (payment.status !== "SUCCESSFUL") return;
  const payments = readList(KEYS.payments);
  const cached = { ...payment, manual: false };
  const index = payments.findIndex(item => item.id === cached.id);
  if (index === -1) payments.unshift(cached);
  else payments[index] = { ...payments[index], ...cached };
  saveJson(KEYS.payments, payments);
}

export function fetchStaffAssignments() {
  return apiRequest("/staff/assignments");
}

export function fetchStaffServices(staffId) {
  return apiRequest(`/staff/${encodeURIComponent(staffId)}/services`);
}

export function assignServicesToStaff(staffId, serviceIds) {
  return apiRequest(`/staff/${encodeURIComponent(staffId)}/services`, {
    method: "POST",
    body: JSON.stringify({ serviceIds })
  });
}

export function replaceStaffServices(staffId, serviceIds) {
  return apiRequest(`/staff/${encodeURIComponent(staffId)}/services`, {
    method: "PUT",
    body: JSON.stringify({ serviceIds })
  });
}

export function removeStaffService(staffId, serviceId) {
  return apiRequest(`/staff/${encodeURIComponent(staffId)}/services/${encodeURIComponent(serviceId)}`, {
    method: "DELETE"
  });
}

export function upsertStaffAccount(staffId, payload) {
  return apiRequest(`/stylists/${encodeURIComponent(staffId)}/account`, {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

export function fetchMyAssignedServices() {
  return apiRequest("/staff/me/services");
}

export function fetchStylistsForService(serviceId) {
  return apiRequest(`/services/${encodeURIComponent(serviceId)}/stylists`);
}

export function fetchAvailability(serviceId, stylistId, date) {
  const query = new URLSearchParams({ serviceId, stylistId, date });
  return apiRequest(`/appointments/availability?${query}`);
}
