import { apiRequest, storeAuthResponse, clearAuthSession, syncBackendData } from "./api.js";
import { KEYS, readJson } from "./storage.js";

export function hasValidAdminSession() {
  const session = readJson(KEYS.session, null);
  const token = readJson(KEYS.authToken, null);
  if (session?.role === "ADMIN" && token?.accessToken && token.expiresAt > Date.now()) return true;
  if (session?.role === "ADMIN") clearAuthSession();
  return false;
}

export async function loginAdmin({ email, password }) {
  const response = await apiRequest("/auth/login", {
    method: "POST",
    body: JSON.stringify({
      email: String(email || "").trim().toLowerCase(),
      password: String(password || "")
    })
  });
  if (response.role !== "ADMIN") throw new Error("This account does not have administrator access.");
  storeAuthResponse(response);
  await syncBackendData();
}

export const signOutAdmin = clearAuthSession;
