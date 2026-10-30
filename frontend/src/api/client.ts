import type { ApiErrorBody } from "./types";

const BASE_URL = import.meta.env.VITE_API_URL ?? "/api/v1";

export class ApiError extends Error {
  readonly status: number;
  readonly body?: ApiErrorBody;

  constructor(status: number, body?: ApiErrorBody) {
    super(body?.message ?? `HTTP ${status}`);
    this.status = status;
    this.body = body;
  }
}

let unauthorizedHandler: (() => void) | null = null;

export function onUnauthorized(handler: (() => void) | null) {
  unauthorizedHandler = handler;
}

function authHeaders(init: RequestInit = {}): Headers {
  const headers = new Headers(init.headers);
  const isFormData = typeof FormData !== "undefined" && init.body instanceof FormData;
  if (!headers.has("Content-Type") && init.body && !isFormData) {
    headers.set("Content-Type", "application/json");
  }
  return headers;
}

function shouldLogoutOn401(path: string) {
  return path !== "/auth/me"
    && path !== "/auth/login"
    && path !== "/auth/register"
    && path !== "/auth/logout"
    && path !== "/auth/verify-email"
    && path !== "/auth/forgot-password"
    && path !== "/auth/reset-password"
    && path !== "/auth/resend-verification";
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(`${BASE_URL}${path}`, {
    ...init,
    credentials: "include",
    headers: authHeaders(init),
  });
  if (response.status === 204) {
    return undefined as T;
  }
  const text = await response.text();
  let data: unknown = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = undefined;
    }
  }
  if (!response.ok) {
    if (response.status === 401 && shouldLogoutOn401(path)) {
      unauthorizedHandler?.();
    }
    throw new ApiError(response.status, data as ApiErrorBody | undefined);
  }
  return data as T;
}

export async function apiBlob(path: string): Promise<Blob> {
  const response = await fetch(`${BASE_URL}${path}`, { credentials: "include", headers: authHeaders() });
  if (!response.ok) {
    const text = await response.text();
    let body: ApiErrorBody | undefined;
    try {
      body = text ? JSON.parse(text) : undefined;
    } catch {
      body = undefined;
    }
    if (response.status === 401 && shouldLogoutOn401(path)) {
      unauthorizedHandler?.();
    }
    throw new ApiError(response.status, body);
  }
  return response.blob();
}

export function errorMessage(err: unknown, fallback: string): string {
  if (!(err instanceof ApiError)) return fallback;
  if (err.status === 404) {
    return "No encontramos lo que buscas. Puede que ya no exista.";
  }
  if (err.status === 429 || err.body?.code === "RATE_LIMITED") {
    return "Hay demasiadas peticiones seguidas. Espera un minuto e inténtalo de nuevo.";
  }
  if (err.body?.code === "EMAIL_NOT_VERIFIED") {
    return "Confirma tu correo antes de entrar. Revisa tu bandeja de entrada y la carpeta de spam.";
  }
  if (err.body?.code === "HOSTELERO_NOT_INTERESTED") {
    return "El hostelero aún no ha mostrado interés. No gastes créditos en un contacto frío.";
  }
  if (err.body?.code === "NEED_INTEREST_LIMIT_REACHED") {
    return "Ya has pedido contacto a 3 proveedores para esta necesidad. Espera a que respondan: así cada uno sabe que compite con pocos.";
  }
  if (err.body?.code === "INTEREST_LIMIT_REACHED") {
    return "Ya estás en contacto con el máximo de proveedores. Cierra una necesidad cubierta para pedir más.";
  }
  if (err.body?.code === "INSUFFICIENT_CREDITS") {
    return "No tienes créditos suficientes para aceptar esta conexión.";
  }
  if (err.body?.code === "DISTRIBUTOR_SUSPENDED" || err.body?.code === "HOSTELRY_SUSPENDED") {
    return "Esta cuenta está suspendida. No se puede completar la acción.";
  }
  if (err.body?.code === "FILE_TOO_LARGE") {
    return "La imagen no puede superar 5 MB (el catálogo PDF, 10 MB).";
  }
  if (err.body?.code === "INVALID_FILE") {
    return "Usa JPEG, PNG o WebP para fotos, y PDF para el catálogo.";
  }
  if (err.body?.code === "GALLERY_FULL") {
    return "Puedes subir hasta 6 fotos en la galería.";
  }
  if (err.body?.code === "MAIL_SEND_FAILED") {
    return "No se pudo enviar el correo. Inténtalo de nuevo en unos minutos.";
  }
  if (err.body?.code === "CATEGORY_NOT_IN_CATALOG") {
    return "Esa zona solo puede repartir categorías que ya hayas marcado en Escaparate.";
  }
  if (err.body?.code === "CATALOG_CATEGORIES_REQUIRED") {
    return "Define primero qué vendes en Escaparate y luego asigna categorías a cada zona.";
  }
  if (err.body?.code === "TOO_MANY_RECIPIENTS") {
    return "Puedes enviar el correo a 50 negocios como máximo de una vez.";
  }
  if (err.body?.code === "TOO_MANY_GROUPS") {
    return "Has llegado al máximo de grupos de correo.";
  }
  if (err.body?.code === "TOO_MANY_MEMBERS") {
    return "Ese grupo ya tiene demasiados negocios.";
  }
  if (err.body?.code === "CONNECTION_NOT_ACCEPTED") {
    return "Solo puedes valorar, reportar o enviar correo cuando la conexión ya está aceptada.";
  }
  if (err.body?.code === "ALREADY_REPORTED") {
    return "Ya enviaste un reporte de este negocio. Un administrador lo revisará.";
  }
  if (err.body?.code === "REPORT_ALREADY_RESOLVED") {
    return "Este reporte ya está resuelto.";
  }
  if (err.body?.code === "AREA_TOO_SMALL") {
    return "La zona es demasiado pequeña. Amplía el polígono.";
  }
  if (err.body?.code === "AREA_TOO_LARGE") {
    return "La zona es demasiado grande. Reduce el polígono.";
  }
  if (err.body?.code === "AREA_OUTSIDE_LAUNCH") {
    return "En este lanzamiento el local y las zonas tienen que estar en Galicia (Vigo–Pontevedra).";
  }
  if (err.body?.code === "STRIPE_NOT_CONFIGURED") {
    return "El pago con tarjeta no está disponible ahora mismo. Escríbenos y te cargamos los créditos.";
  }
  if (err.body?.code === "STRIPE_ERROR") {
    return "Stripe no pudo abrir el pago. Inténtalo de nuevo o pide créditos a un administrador.";
  }
  if (err.body?.code === "CHECKOUT_UNAVAILABLE") {
    return "Este pack no se puede comprar ahora mismo.";
  }
  if (err.body?.code === "VALIDATION_ERROR") {
    return formatValidation(err.body?.details) || "Revisa los datos del formulario. Hay algún campo obligatorio o con un formato que el servidor no acepta.";
  }
  return err.message || fallback;
}

function formatValidation(details?: string[]): string {
  if (!details?.length) {
    return "";
  }
  return details.map(translateValidationDetail).join(" ");
}

function translateValidationDetail(detail: string): string {
  const colon = detail.indexOf(": ");
  const field = colon === -1 ? "" : detail.slice(0, colon);
  const msg = colon === -1 ? detail : detail.slice(colon + 2);
  const labels: Record<string, string> = {
    email: "Email",
    phone: "Teléfono",
    tradeName: "Nombre comercial",
    companyName: "Empresa",
    contactName: "Persona de contacto",
    city: "Ciudad",
    province: "Provincia",
    address: "Dirección",
    establishmentTypeId: "Tipo de establecimiento",
    categoryIds: "Categorías",
    establishmentTypeIds: "Tipos de establecimiento",
    latitude: "Ubicación",
    longitude: "Ubicación",
    bio: "Bio",
    commercialDescription: "Descripción comercial",
  };
  const label = labels[field] ?? field;
  if (/well-formed email|email address/i.test(msg)) {
    return `${label}: usa un correo del tipo nombre@dominio.com.`;
  }
  if (/must not be blank|must not be empty|must not be null|is required/i.test(msg)) {
    return `${label}: este campo es obligatorio.`;
  }
  if (/size must be between|length/i.test(msg)) {
    return `${label}: el texto es demasiado largo.`;
  }
  return label ? `${label}: ${msg}` : msg;
}

export function isNotFound(err: unknown): boolean {
  return err instanceof ApiError && err.status === 404;
}
