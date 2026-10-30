import type {
  DayOfWeek,
  DeliveryFrequency,
  DistributorPublic,
  LeadTime,
  MatchStatus,
  MonthlySpend,
  NeedResponse,
  NeedStatus,
  NeedUrgency,
  SwitchReason,
  VolumeUnit,
} from "../api/types";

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

export const VOLUME_UNIT_OPTIONS: { value: VolumeUnit; label: string; one: string }[] = [
  { value: "BOXES", label: "cajas", one: "caja" },
  { value: "KEGS", label: "barriles", one: "barril" },
  { value: "KG", label: "kg", one: "kg" },
  { value: "LITERS", label: "litros", one: "litro" },
  { value: "UNITS", label: "unidades", one: "unidad" },
];

export const FREQUENCY_OPTIONS: { value: DeliveryFrequency; label: string; per: string; perMonth: number }[] = [
  { value: "DAILY", label: "A diario", per: "día", perMonth: 26 },
  { value: "TWICE_WEEK", label: "2 veces/semana", per: "reparto", perMonth: 8.7 },
  { value: "WEEKLY", label: "Semanal", per: "semana", perMonth: 4.3 },
  { value: "BIWEEKLY", label: "Cada 15 días", per: "quincena", perMonth: 2.2 },
  { value: "MONTHLY", label: "Mensual", per: "mes", perMonth: 1 },
];

/** Unidad que tiene sentido por defecto para cada categoría del catálogo. */
export function defaultUnitFor(categoryCode?: string): VolumeUnit {
  if (categoryCode === "BEBIDAS") return "BOXES";
  if (categoryCode === "CAFES_INFUSIONES" || categoryCode === "FRESCOS" || categoryCode === "CONGELADOS") return "KG";
  if (categoryCode === "ALIMENTACION") return "BOXES";
  return "UNITS";
}

/** «20 cajas por semana · ≈ 86 cajas/mes», o null si no hay cantidad. */
export function volumeLabel(need: Pick<NeedResponse, "volumeAmount" | "volumeUnit" | "deliveryFrequency">): string | null {
  if (!need.volumeAmount || !need.volumeUnit) return null;
  const unit = VOLUME_UNIT_OPTIONS.find((option) => option.value === need.volumeUnit);
  const name = need.volumeAmount === 1 ? unit?.one : unit?.label;
  const frequency = FREQUENCY_OPTIONS.find((option) => option.value === need.deliveryFrequency);
  if (!frequency) return `${need.volumeAmount} ${name} por pedido`;
  const base = `${need.volumeAmount} ${name} por ${frequency.per}`;
  if (frequency.value === "MONTHLY") return base;
  const monthly = Math.round(need.volumeAmount * frequency.perMonth);
  return `${base} · ≈ ${monthly.toLocaleString("es-ES")} ${unit?.label}/mes`;
}

/** Cuántos datos concretos del pedido dio el hostelero (para que el distribuidor juzgue el lead). */
export function leadDetail(need: NeedResponse): { filled: number; total: number } {
  const fields = [
    need.urgency,
    need.monthlySpend,
    need.switchReason,
    need.volumeAmount,
    need.deliveryFrequency,
    need.products,
  ];
  return { filled: fields.filter((value) => value !== null && value !== undefined && value !== "").length, total: fields.length };
}

export const DAY_OPTIONS: { value: DayOfWeek; label: string; short: string }[] = [
  { value: "MONDAY", label: "Lunes", short: "L" },
  { value: "TUESDAY", label: "Martes", short: "M" },
  { value: "WEDNESDAY", label: "Miércoles", short: "X" },
  { value: "THURSDAY", label: "Jueves", short: "J" },
  { value: "FRIDAY", label: "Viernes", short: "V" },
  { value: "SATURDAY", label: "Sábado", short: "S" },
  { value: "SUNDAY", label: "Domingo", short: "D" },
];

export const LEAD_TIME_OPTIONS: { value: LeadTime; label: string }[] = [
  { value: "SAME_DAY", label: "El mismo día" },
  { value: "NEXT_DAY", label: "En 24 h" },
  { value: "TWO_THREE_DAYS", label: "En 2–3 días" },
  { value: "WEEKLY", label: "En su ruta semanal" },
];

/** Nombre que ve el hostelero: el real solo tras aceptar la conexión. */
export function distributorName(distributor: Pick<DistributorPublic, "companyName" | "alias">): string {
  return distributor.companyName || distributor.alias || "Distribuidor de tu zona";
}

function optionLabel<T extends string>(options: { value: T; label: string }[], value?: T | null): string | null {
  return options.find((option) => option.value === value)?.label ?? null;
}

export const urgencyLabel = (value?: NeedUrgency | null) => optionLabel(URGENCY_OPTIONS, value);
export const spendLabel = (value?: MonthlySpend | null) => optionLabel(SPEND_OPTIONS, value);
export const switchReasonLabel = (value?: SwitchReason | null) => optionLabel(SWITCH_REASON_OPTIONS, value);
export const leadTimeLabel = (value?: LeadTime | null) => optionLabel(LEAD_TIME_OPTIONS, value);
export const frequencyLabel = (value?: DeliveryFrequency | null) => optionLabel(FREQUENCY_OPTIONS, value);
