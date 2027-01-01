import { useMemo, useState } from "react";
import { api } from "./api";
import { AuthContext } from "./auth-context";

function decodeRole(token) {
  try {
    const payload = JSON.parse(atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")));
    const value = payload.role || payload.roles?.[0] || payload.authorities?.[0] || "CUSTOMER";
    return String(value).replace(/^ROLE_/, "").toUpperCase();
  } catch {
    return "CUSTOMER";
  }
}

export function AuthProvider({ children }) {
  const [accessToken, setAccessToken] = useState(localStorage.getItem("glowbook_access"));
  const [refreshToken, setRefreshToken] = useState(localStorage.getItem("glowbook_refresh"));
  const role = useMemo(() => (accessToken ? decodeRole(accessToken) : null), [accessToken]);

  async function login(email, password) {
    const { data } = await api.post("/api/v1/auth/login", { email, password });
    localStorage.setItem("glowbook_access", data.accessToken);
    localStorage.setItem("glowbook_refresh", data.refreshToken);
    setAccessToken(data.accessToken);
    setRefreshToken(data.refreshToken);
    return decodeRole(data.accessToken);
  }

  async function register(name, email, password) {
    await api.post("/api/v1/auth/register", { name, email, password });
  }

  async function logout() {
    if (refreshToken) {
      try {
        await api.post("/api/v1/auth/logout", { refreshToken });
      } catch (error) {
        console.warn("Server logout failed; local session cleared.", error);
      }
    }
    localStorage.removeItem("glowbook_access");
    localStorage.removeItem("glowbook_refresh");
    setAccessToken(null);
    setRefreshToken(null);
  }

  return (
    <AuthContext.Provider value={{ accessToken, role, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

