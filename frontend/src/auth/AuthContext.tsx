import { createContext, useContext, useMemo, useState, type ReactNode } from "react";
import { api } from "../api/client";
import type { AuthResponse, Role, UserResponse } from "../api/types";

interface AuthState {
  token: string | null;
  user: UserResponse | null;
  login: (email: string, password: string) => Promise<UserResponse>;
  register: (email: string, password: string, role: Role, gdprConsent: boolean) => Promise<UserResponse>;
  logout: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

function readUser(): UserResponse | null {
  const raw = localStorage.getItem("user");
  return raw ? (JSON.parse(raw) as UserResponse) : null;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem("token"));
  const [user, setUser] = useState<UserResponse | null>(readUser);

  const persist = (response: AuthResponse) => {
    localStorage.setItem("token", response.token);
    localStorage.setItem("user", JSON.stringify(response.user));
    setToken(response.token);
    setUser(response.user);
    return response.user;
  };

  const value = useMemo<AuthState>(
    () => ({
      token,
      user,
      async login(email, password) {
        return persist(await api<AuthResponse>("/auth/login", {
          method: "POST",
          body: JSON.stringify({ email, password }),
        }));
      },
      async register(email, password, role, gdprConsent) {
        return persist(await api<AuthResponse>("/auth/register", {
          method: "POST",
          body: JSON.stringify({ email, password, role, gdprConsent }),
        }));
      },
      logout() {
        localStorage.removeItem("token");
        localStorage.removeItem("user");
        setToken(null);
        setUser(null);
      },
    }),
    [token, user],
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
