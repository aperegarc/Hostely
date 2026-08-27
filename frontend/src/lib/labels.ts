import type { MatchStatus, NeedStatus } from "../api/types";

export function needStatusLabel(status: NeedStatus | string): string {
  if (status === "ACTIVE") return "Activa";
  if (status === "DRAFT") return "Borrador";
  if (status === "CLOSED") return "Cerrada";
  if (status === "EXPIRED") return "Caducada";
  return status;
}

export function matchStatusLabel(status: MatchStatus | string): string {
  if (status === "OPEN") return "Compatible";
  if (status === "INTERESTED") return "El hostelero está interesado";
  if (status === "UNLOCKED") return "Conexión aceptada";
  if (status === "CONTACTED") return "Ficha enviada";
  if (status === "CLOSED") return "Cerrada";
  return status;
}

export function establishmentIcon(code?: string): string {
  if (code === "BAR") return "local_bar";
  if (code === "CAFETERIA") return "local_cafe";
  if (code === "HOTEL" || code === "HOSTAL") return "hotel";
  if (code === "PUB" || code === "DISCOTECA") return "nightlife";
  if (code === "CATERING") return "dinner_dining";
  if (code === "COMIDA_RAPIDA") return "fastfood";
  if (code === "PASTELERIA") return "cake";
  return "restaurant";
}

export function todayLabel(): string {
  return new Date().toLocaleDateString("es-ES", {
    weekday: "long",
    day: "numeric",
    month: "long",
  });
}
