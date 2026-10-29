import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { AuthProvider } from "../auth/AuthContext";
import { ProtectedRoute } from "./ProtectedRoute";
import { mockApi } from "../test/mockApi";
import { user } from "../test/fixtures";

function renderAt(path: string) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/login" element={<p>Pantalla de login</p>} />
          <Route element={<ProtectedRoute />}>
            <Route path="/app/dashboard" element={<p>Inicio</p>} />
            <Route element={<ProtectedRoute roles={["DISTRIBUTOR"]} />}>
              <Route path="/app/credits" element={<p>Créditos</p>} />
            </Route>
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

describe("ProtectedRoute", () => {
  it("sends anonymous visitors to the login screen", async () => {
    mockApi({ "GET /auth/me": { status: 401 } });
    renderAt("/app/dashboard");
    expect(await screen.findByText("Pantalla de login")).toBeInTheDocument();
  });

  it("lets a signed-in user in", async () => {
    mockApi({ "GET /auth/me": { body: user() } });
    renderAt("/app/dashboard");
    expect(await screen.findByText("Inicio")).toBeInTheDocument();
  });

  it("keeps a hostelero out of distributor-only pages", async () => {
    mockApi({ "GET /auth/me": { body: user({ role: "HOSTELER" }) } });
    renderAt("/app/credits");
    expect(await screen.findByText("Inicio")).toBeInTheDocument();
    expect(screen.queryByText("Créditos")).not.toBeInTheDocument();
  });
});
