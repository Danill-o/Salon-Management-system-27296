import { apiRequest, clearAuthSession, storeAuthResponse } from "./api.js";
import { KEYS, readJson, readList, saveJson } from "./storage.js";
import { PHONE_HINT, normalizeRwandaPhone } from "./rwanda.js";

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function currentCustomer() {
  const session = readJson(KEYS.session, null);
  const token = readJson(KEYS.authToken, null);
  if (session?.role !== "CUSTOMER" || !session.id || !token?.accessToken || token.expiresAt <= Date.now()) return null;
  return session;
}

export async function registerCustomer({ name, phone, email, password }) {
  name = String(name || "").trim();
  email = String(email || "").trim().toLowerCase();
  password = String(password || "");
  const normalizedPhone = normalizeRwandaPhone(phone);
  if (name.length < 2 || !EMAIL.test(email) || password.length < 10 || password.length > 72) {
    throw new Error("Check your name, email, and password (10 to 72 characters).");
  }
  if (!normalizedPhone) throw new Error(`Enter a valid Rwanda phone number. ${PHONE_HINT}`);
  const response = await apiRequest("/auth/register", {
    method: "POST",
    body: JSON.stringify({ name, phone: normalizedPhone, email, password })
  });
  return storeAuthResponse(response);
}

export async function loginCustomer({ email, password }) {
  const response = await apiRequest("/auth/login", {
    method: "POST",
    body: JSON.stringify({
      email: String(email || "").trim().toLowerCase(),
      password: String(password || "")
    })
  });
  if (response.role !== "CUSTOMER") throw new Error("This account does not have customer access.");
  return storeAuthResponse(response);
}

export async function updateCustomerProfile({ id, name, phone, email, preferences }) {
  name = String(name || "").trim();
  email = String(email || "").trim().toLowerCase();
  const normalizedPhone = normalizeRwandaPhone(phone);
  if (name.length < 2 || !EMAIL.test(email)) throw new Error("Enter a valid name and email address.");
  if (!normalizedPhone) throw new Error(`Enter a valid Rwanda phone number. ${PHONE_HINT}`);
  const existing = readList(KEYS.users).find(user => user.id === id);
  const response = await apiRequest("/auth/me", {
    method: "PUT",
    body: JSON.stringify({ name, phone: normalizedPhone, email })
  });
  const updated = {
    ...existing,
    ...response,
    id: response.customerId || response.id,
    accountId: response.id,
    role: response.role,
    preferences: String(preferences || "").trim().slice(0, 300)
  };
  const users = readList(KEYS.users).filter(user => user.id !== id);
  saveJson(KEYS.users, [...users, updated]);
  saveJson(KEYS.session, updated);
  return updated;
}

export function logoutCustomer() {
  clearAuthSession();
  localStorage.removeItem(KEYS.adminSession);
}
