import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { AuthProvider } from "../auth/AuthContext";
import { LoginPage } from "./LoginPage";
import { mockApi } from "../test/mockApi";
import { user } from "../test/fixtures";

function renderLogin() {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={["/login"]}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/app/dashboard" element={<p>Panel</p>} />
          <Route path="/app/admin/users" element={<p>Admin</p>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

async function fillAndSubmit() {
  await userEvent.type(screen.getByLabelText(/Correo electrónico/), "bar@example.com");
  await userEvent.type(screen.getByLabelText(/Contraseña/), "secret-password");
  await userEvent.click(screen.getByRole("button", { name: "Iniciar sesión" }));
}

describe("LoginPage", () => {
  it("logs in and opens the dashboard", async () => {
    const { calls } = mockApi({
      "GET /auth/me": { status: 401 },
      "POST /auth/login": { body: { user: user() } },
    });
    renderLogin();
    await fillAndSubmit();
    expect(await screen.findByText("Panel")).toBeInTheDocument();
    expect(calls.find((c) => c.path === "/auth/login")?.body).toEqual({
      email: "bar@example.com",
      password: "secret-password",
    });
  });

  it("sends admins to the admin area", async () => {
    mockApi({
      "GET /auth/me": { status: 401 },
      "POST /auth/login": { body: { user: user({ role: "ADMIN" }) } },
    });
    renderLogin();
    await fillAndSubmit();
    expect(await screen.findByText("Admin")).toBeInTheDocument();
  });

  it("explains an unverified email instead of calling the account suspended", async () => {
    mockApi({
      "GET /auth/me": { status: 401 },
      "POST /auth/login": { status: 422, body: { code: "EMAIL_NOT_VERIFIED", message: "x" } },
    });
    renderLogin();
    await fillAndSubmit();
    expect(await screen.findByText(/Confirma tu correo/)).toBeInTheDocument();
  });

  it("tells a suspended account why it cannot enter", async () => {
    mockApi({
      "GET /auth/me": { status: 401 },
      "POST /auth/login": { status: 403, body: { code: "FORBIDDEN", message: "Esta cuenta está suspendida" } },
    });
    renderLogin();
    await fillAndSubmit();
    expect(await screen.findByText("Esta cuenta está suspendida.")).toBeInTheDocument();
  });

  it("shows a clear message for wrong credentials", async () => {
    mockApi({
      "GET /auth/me": { status: 401 },
      "POST /auth/login": { status: 401, body: { code: "UNAUTHORIZED", message: "Email o contraseña incorrectos" } },
    });
    renderLogin();
    await fillAndSubmit();
    expect(await screen.findByText("Email o contraseña incorrectos")).toBeInTheDocument();
  });
});
