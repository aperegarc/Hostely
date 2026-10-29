import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { OpportunityDetailPage } from "./OpportunityDetailPage";
import { mockApi } from "../test/mockApi";
import { WALLET, opportunity } from "../test/fixtures";
import type { PublicOpportunity } from "../api/types";

const CONTACT = {
  tradeName: "Taberna Calidade",
  contactName: "Uxía",
  phone: "666333444",
  email: "uxia@calidade.example",
} as PublicOpportunity["contact"];

const TEMPLATE = { subject: "Hola", body: "Somos...", custom: false };

function renderDetail() {
  return render(
    <MemoryRouter initialEntries={["/app/opportunities/match-1"]}>
      <Routes>
        <Route path="/app/opportunities/:id" element={<OpportunityDetailPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

describe("OpportunityDetailPage", () => {
  it("shows lead quality and competition before paying, never the contact", async () => {
    mockApi({
      "GET /distributor/opportunities/match-1": { body: opportunity({ otherProviders: 2 }) },
      "GET /credits": { body: WALLET },
      "GET /distributor/introductions/template": { body: TEMPLATE },
    });
    renderDetail();
    expect(await screen.findByText("Ha pedido contacto a 3 proveedores, tú incluido.")).toBeInTheDocument();
    expect(screen.getAllByText("Lo necesito ya").length).toBeGreaterThan(0);
    expect(screen.getAllByText("> 3.000 €/mes").length).toBeGreaterThan(0);
    expect(screen.getByText(/te quedarían 2/)).toBeInTheDocument();
    expect(screen.queryByText("666333444")).not.toBeInTheDocument();
  });

  it("accepts the connection, reveals the contact and records the outcome", async () => {
    let state = opportunity();
    let balance = 3;
    const { calls } = mockApi({
      "GET /distributor/opportunities/match-1": () => ({ body: state }),
      "GET /credits": () => ({ body: { ...WALLET, balance } }),
      "GET /distributor/introductions/template": { body: TEMPLATE },
      "POST /leads/match-1/unlock": () => {
        balance = 2;
        state = opportunity({ status: "UNLOCKED", unlocked: true, contact: CONTACT });
        return { body: state };
      },
      "POST /distributor/opportunities/match-1/outcome": (init) => {
        const { outcome } = JSON.parse(String(init.body));
        state = { ...state, outcome };
        return { body: state };
      },
    });
    renderDetail();

    await userEvent.click(await screen.findByRole("button", { name: /Aceptar conexión · 1 crédito/ }));
    expect((await screen.findAllByText(/666333444/)).length).toBeGreaterThan(0);

    const won = screen.getByRole("button", { name: "Sí, es cliente" });
    await userEvent.click(won);
    await waitFor(() => expect(won).toHaveAttribute("aria-pressed", "true"));
    await userEvent.click(won);
    await waitFor(() => expect(won).toHaveAttribute("aria-pressed", "false"));

    const outcomes = calls.filter((c) => c.path.endsWith("/outcome")).map((c) => c.body);
    expect(outcomes).toEqual([{ outcome: "WON" }, { outcome: null }]);
  });

  it("tells the distributor when they are out of credits", async () => {
    mockApi({
      "GET /distributor/opportunities/match-1": { body: opportunity() },
      "GET /credits": { body: { ...WALLET, balance: 0 } },
      "GET /distributor/introductions/template": { body: TEMPLATE },
      "POST /leads/match-1/unlock": { status: 422, body: { code: "INSUFFICIENT_CREDITS", message: "x" } },
    });
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: /Aceptar conexión/ }));
    expect(await screen.findByText(/No tienes créditos suficientes/)).toBeInTheDocument();
  });
});
