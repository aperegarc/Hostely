import { vi } from "vitest";

type Handler = (init: RequestInit) => { status?: number; body?: unknown };

export interface RecordedCall {
  method: string;
  path: string;
  body: unknown;
}

/**
 * Replaces global fetch with a route table keyed by "METHOD /path" (path relative to /api/v1).
 * Unknown routes answer 404 so a test fails loudly instead of hanging.
 */
export function mockApi(routes: Record<string, Handler | { status?: number; body?: unknown }>) {
  const calls: RecordedCall[] = [];
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = typeof input === "string" ? input : input.toString();
    const path = url.replace(/^.*\/api\/v1/, "");
    const method = (init.method ?? "GET").toUpperCase();
    let body: unknown = init.body;
    if (typeof init.body === "string") {
      try {
        body = JSON.parse(init.body);
      } catch {
        body = init.body;
      }
    }
    calls.push({ method, path, body });
    const route = routes[`${method} ${path}`];
    const result = typeof route === "function" ? route(init) : route ?? { status: 404, body: { code: "NOT_FOUND" } };
    const status = result.status ?? 200;
    const text = result.body === undefined ? "" : JSON.stringify(result.body);
    return new Response(status === 204 ? null : text, { status });
  });
  vi.stubGlobal("fetch", fetchMock);
  return { calls, fetchMock };
}
