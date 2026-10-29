import { describe, expect, it, vi } from "vitest";
import { api, ApiError, errorMessage, onUnauthorized } from "./client";
import { mockApi } from "../test/mockApi";

describe("api", () => {
  it("parses JSON, sends cookies and a JSON content type", async () => {
    const { fetchMock } = mockApi({ "POST /needs": { status: 201, body: { id: "n1" } } });
    const result = await api<{ id: string }>("/needs", { method: "POST", body: JSON.stringify({ a: 1 }) });
    expect(result).toEqual({ id: "n1" });
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect(init.credentials).toBe("include");
    expect(new Headers(init.headers).get("Content-Type")).toBe("application/json");
  });

  it("does not force a JSON content type on multipart uploads", async () => {
    const { fetchMock } = mockApi({ "POST /hostelries/me/photos": { body: {} } });
    await api("/hostelries/me/photos", { method: "POST", body: new FormData() });
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect(new Headers(init.headers).has("Content-Type")).toBe(false);
  });

  it("returns undefined for 204 responses", async () => {
    mockApi({ "POST /auth/logout": { status: 204 } });
    await expect(api("/auth/logout", { method: "POST" })).resolves.toBeUndefined();
  });

  it("throws ApiError with the server error body", async () => {
    mockApi({ "POST /leads/m1/unlock": { status: 422, body: { code: "INSUFFICIENT_CREDITS", message: "x" } } });
    const error = (await api("/leads/m1/unlock", { method: "POST" }).catch((e) => e)) as ApiError;
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(422);
    expect(error.body?.code).toBe("INSUFFICIENT_CREDITS");
  });

  it("calls the unauthorized handler on 401, except for the session probe", async () => {
    const handler = vi.fn();
    onUnauthorized(handler);
    mockApi({ "GET /auth/me": { status: 401 }, "GET /needs/me": { status: 401 } });
    await api("/auth/me").catch(() => undefined);
    expect(handler).not.toHaveBeenCalled();
    await api("/needs/me").catch(() => undefined);
    expect(handler).toHaveBeenCalledTimes(1);
    onUnauthorized(null);
  });
});

describe("errorMessage", () => {
  const err = (status: number, code?: string, details?: string[]) =>
    new ApiError(status, code ? { code, message: "server text", details } : undefined);

  it("falls back for non-API errors", () => {
    expect(errorMessage(new Error("boom"), "Fallback")).toBe("Fallback");
  });

  it("maps business error codes to Spanish copy", () => {
    expect(errorMessage(err(422, "INTEREST_LIMIT_REACHED"), "f")).toMatch(/máximo de proveedores/);
    expect(errorMessage(err(422, "INSUFFICIENT_CREDITS"), "f")).toMatch(/créditos suficientes/);
    expect(errorMessage(err(429), "f")).toMatch(/demasiadas peticiones/);
  });

  it("never mentions local dev tooling to real users", () => {
    for (const code of ["EMAIL_NOT_VERIFIED", "MAIL_SEND_FAILED", "STRIPE_NOT_CONFIGURED"]) {
      expect(errorMessage(err(400, code), "f")).not.toMatch(/Mailpit|backend|local/i);
    }
    expect(errorMessage(err(404), "f")).not.toMatch(/backend/i);
  });

  it("translates validation details field by field", () => {
    const message = errorMessage(
      err(400, "VALIDATION_ERROR", ["email: must be a well-formed email address", "tradeName: must not be blank"]),
      "f",
    );
    expect(message).toContain("Email: usa un correo del tipo nombre@dominio.com.");
    expect(message).toContain("Nombre comercial: este campo es obligatorio.");
  });

  it("uses the server message for unknown codes", () => {
    expect(errorMessage(err(400, "SOMETHING_NEW"), "f")).toBe("server text");
  });
});
