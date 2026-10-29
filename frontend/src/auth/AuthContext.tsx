import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, onUnauthorized } from "../api/client";
import type { AuthResponse, Role, UserResponse } from "../api/types";

interface AuthState {
  user: UserResponse | null;
  ready: boolean;
  login: (email: string, password: string) => Promise<UserResponse>;
  register: (email: string, password: string, role: Role, gdprConsent: boolean) => Promise<AuthResponse>;
  acceptSession: (user: UserResponse) => void;
  logout: () => Promise<void>;
  endSession: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [ready, setReady] = useState(false);

  const endSession = useCallback(() => {
    setUser(null);
  }, []);

  useEffect(() => {
    onUnauthorized(() => {
      setUser(null);
      if (window.location.pathname.startsWith("/app")) {
        window.location.assign("/login");
      }
    });
    api<UserResponse>("/auth/me")
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setReady(true));
    return () => onUnauthorized(null);
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const response = await api<AuthResponse>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
    setUser(response.user);
    return response.user;
  }, []);

  const register = useCallback(async (email: string, password: string, role: Role, gdprConsent: boolean) => {
    const response = await api<AuthResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password, role, gdprConsent }),
    });
    if (!response.verificationRequired && response.user.status === "ACTIVE") {
      setUser(response.user);
    }
    return response;
  }, []);

  const acceptSession = useCallback((next: UserResponse) => {
    setUser(next);
  }, []);

  const logout = useCallback(async () => {
    try {
      await api("/auth/logout", { method: "POST" });
    } catch {
      /* la cookie puede haber caducado ya */
    }
    endSession();
  }, [endSession]);

  const value = useMemo<AuthState>(
    () => ({ user, ready, login, register, acceptSession, logout, endSession }),
    [user, ready, login, register, acceptSession, logout, endSession],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return ctx;
}
