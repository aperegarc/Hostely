import type { MatchStatus, MonthlySpend, NeedStatus, NeedUrgency, SwitchReason } from "../api/types";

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

export const URGENCY_OPTIONS: { value: NeedUrgency; label: string }[] = [
  { value: "NOW", label: "Lo necesito ya" },
  { value: "THIS_MONTH", label: "Este mes" },
  { value: "EXPLORING", label: "Solo comparando" },
];

export const SPEND_OPTIONS: { value: MonthlySpend; label: string }[] = [
  { value: "UNDER_300", label: "< 300 €/mes" },
  { value: "FROM_300_TO_1000", label: "300–1.000 €/mes" },
  { value: "FROM_1000_TO_3000", label: "1.000–3.000 €/mes" },
  { value: "OVER_3000", label: "> 3.000 €/mes" },
];

export const SWITCH_REASON_OPTIONS: { value: SwitchReason; label: string }[] = [
  { value: "NEW_OPENING", label: "Apertura nueva" },
  { value: "PRICE", label: "Busco mejor precio" },
  { value: "SERVICE", label: "Mal servicio actual" },
  { value: "MORE_OPTIONS", label: "Quiero más opciones" },
  { value: "OTHER", label: "Otro motivo" },
];

function optionLabel<T extends string>(options: { value: T; label: string }[], value?: T | null): string | null {
  return options.find((option) => option.value === value)?.label ?? null;
}

export const urgencyLabel = (value?: NeedUrgency | null) => optionLabel(URGENCY_OPTIONS, value);
export const spendLabel = (value?: MonthlySpend | null) => optionLabel(SPEND_OPTIONS, value);
export const switchReasonLabel = (value?: SwitchReason | null) => optionLabel(SWITCH_REASON_OPTIONS, value);
