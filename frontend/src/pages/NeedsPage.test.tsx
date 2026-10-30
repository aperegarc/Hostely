import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { NeedsPage } from "./NeedsPage";
import { mockApi } from "../test/mockApi";
import { BEBIDAS, CAFES, need } from "../test/fixtures";

describe("NeedsPage", () => {
  it("publishes a qualified need and activates it", async () => {
    let published = false;
    const { calls } = mockApi({
      "GET /catalog/categories": { body: [BEBIDAS, CAFES] },
      "GET /needs/me": () => ({
        body: published ? [need({ title: "Café para barra", category: CAFES, urgency: "NOW" })] : [],
      }),
      "POST /needs": { status: 201, body: need({ id: "new-need", status: "DRAFT" }) },
      "POST /needs/new-need/activate": () => {
        published = true;
        return { body: need({ id: "new-need" }) };
      },
    });
    render(<NeedsPage />);

    await userEvent.click(await screen.findByRole("button", { name: "Café e infusiones para barra" }));
    await userEvent.clear(screen.getByLabelText("Qué necesitas"));
    await userEvent.type(screen.getByLabelText("Qué necesitas"), "Café para barra");
    await userEvent.click(screen.getByRole("button", { name: "Lo necesito ya" }));
    await userEvent.click(screen.getByRole("button", { name: "> 3.000 €/mes" }));
    await userEvent.click(screen.getByRole("button", { name: "Mal servicio actual" }));
    await userEvent.type(screen.getByLabelText("Cantidad por pedido"), "6");
    await userEvent.click(screen.getByRole("button", { name: "Semanal" }));
    await userEvent.type(screen.getByLabelText("Productos o marcas"), "Café en grano Illy");
    expect(screen.getByText("6 kg por semana · ≈ 26 kg/mes")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Lo necesito ya" })).toHaveAttribute("aria-pressed", "true");
    await userEvent.click(screen.getByRole("button", { name: "Publicar" }));

    await waitFor(() => expect(calls.some((c) => c.path === "/needs/new-need/activate")).toBe(true));
    expect(calls.find((c) => c.method === "POST" && c.path === "/needs")?.body).toEqual({
      categoryId: CAFES.id,
      title: "Café para barra",
      description: "",
      urgency: "NOW",
      monthlySpend: "OVER_3000",
      switchReason: "SERVICE",
      volumeAmount: 6,
      volumeUnit: "KG",
      deliveryFrequency: "WEEKLY",
      products: "Café en grano Illy",
    });
    expect(await screen.findByText("Café para barra")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Lo necesito ya" })).toHaveAttribute("aria-pressed", "false");
  });

  it("toggles a qualifier off when clicked twice", async () => {
    mockApi({ "GET /catalog/categories": { body: [BEBIDAS] }, "GET /needs/me": { body: [] } });
    render(<NeedsPage />);
    const chip = await screen.findByRole("button", { name: "Este mes" });
    await userEvent.click(chip);
    await userEvent.click(chip);
    expect(chip).toHaveAttribute("aria-pressed", "false");
  });

  it("shows the server reason when publishing fails", async () => {
    mockApi({
      "GET /catalog/categories": { body: [BEBIDAS] },
      "GET /needs/me": { body: [] },
      "POST /needs": { status: 422, body: { code: "HOSTELRY_SUSPENDED", message: "x" } },
    });
    render(<NeedsPage />);
    await userEvent.type(await screen.findByLabelText("Qué necesitas"), "Refrescos");
    await userEvent.click(screen.getByRole("button", { name: "Publicar" }));
    expect(await screen.findByText(/cuenta está suspendida/)).toBeInTheDocument();
  });

  it("closes an active need", async () => {
    let closed = false;
    const { calls } = mockApi({
      "GET /catalog/categories": { body: [BEBIDAS] },
      "GET /needs/me": () => ({ body: [need({ status: closed ? "CLOSED" : "ACTIVE" })] }),
      "POST /needs/need-1/close": () => {
        closed = true;
        return { body: need({ status: "CLOSED" }) };
      },
    });
    render(<NeedsPage />);
    await userEvent.click(await screen.findByRole("button", { name: "Cerrar" }));
    await waitFor(() => expect(screen.queryByRole("button", { name: "Cerrar" })).not.toBeInTheDocument());
    expect(calls.some((c) => c.path === "/needs/need-1/close")).toBe(true);
  });
});
