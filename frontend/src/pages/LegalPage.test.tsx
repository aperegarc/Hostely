import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";
import { mockApi } from "../test/mockApi";

async function renderLegal(slug: string) {
  const { LegalPage } = await import("./LegalPage");
  const { AuthProvider } = await import("../auth/AuthContext");
  mockApi({ "GET /auth/me": { status: 401 } });
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[`/legal/${slug}`]}>
        <Routes>
          <Route path="/legal/:slug" element={<LegalPage />} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

afterEach(() => {
  vi.unstubAllEnvs();
  vi.resetModules();
});

describe("LegalPage", () => {
  it("fills the owner identity from build-time settings", async () => {
    vi.stubEnv("VITE_LEGAL_NAME", "Ana Pérez García");
    vi.stubEnv("VITE_LEGAL_NIF", "12345678Z");
    vi.stubEnv("VITE_LEGAL_ADDRESS", "Rúa Exemplo 1, 36001 Pontevedra");
    vi.stubEnv("VITE_LEGAL_EMAIL", "hola@hostely.es");
    vi.stubEnv("VITE_LEGAL_CITY", "Pontevedra");
    vi.stubEnv("VITE_LEGAL_MAIL_PROVIDER", "Brevo (Francia, UE)");
    const { container } = await renderLegal("aviso");
    expect(await screen.findByText(/Ana Pérez García/)).toBeInTheDocument();
    expect(container.textContent).toContain("12345678Z");
    expect(container.textContent).not.toMatch(/\[[^\]]+\]/);
    expect(container.textContent).not.toMatch(/Mailpit/);
  });

  it("makes missing data visible instead of inventing it", async () => {
    vi.stubEnv("VITE_LEGAL_NAME", "");
    const { container } = await renderLegal("privacidad");
    await screen.findAllByText(/Responsable/);
    expect(container.textContent).toContain("[Nombre o razón social]");
  });
});
