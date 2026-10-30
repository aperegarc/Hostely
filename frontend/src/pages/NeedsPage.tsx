import { useEffect, useState, type FormEvent } from "react";
import { api, ApiError, errorMessage } from "../api/client";
import type {
  CatalogItem,
  DeliveryFrequency,
  MonthlySpend,
  NeedResponse,
  NeedUrgency,
  SwitchReason,
  VolumeUnit,
} from "../api/types";
import { Icon } from "../components/Icon";
import { NeedQualifiers } from "../components/NeedQualifiers";
import {
  Badge,
  Card,
  EmptyState,
  ErrorBanner,
  Field,
  Form,
  Page,
  PrimaryButton,
  inputClass,
} from "../components/ui";
import {
  FREQUENCY_OPTIONS,
  SPEND_OPTIONS,
  SWITCH_REASON_OPTIONS,
  URGENCY_OPTIONS,
  VOLUME_UNIT_OPTIONS,
  defaultUnitFor,
  needStatusLabel,
  volumeLabel,
} from "../lib/labels";

/** Single-choice chip group. Not wrapped in a <label>: that would rename every chip after the group title. */
function ChoiceChips<T extends string>({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: { value: T; label: string }[];
  value: T | null;
  onChange: (value: T | null) => void;
}) {
  return (
    <fieldset className="space-y-1 text-sm">
      <legend className="mb-1 text-sm font-semibold text-ink">{label}</legend>
      <div className="flex flex-wrap gap-2">
      {options.map((option) => {
        const selected = option.value === value;
        return (
          <button
            key={option.value}
            type="button"
            aria-pressed={selected}
            className={`rounded-full border px-3 py-1 text-xs font-medium ${
              selected
                ? "border-primary bg-primary text-white"
                : "border-line bg-surface-container text-ink hover:bg-surface-low"
            }`}
            onClick={() => onChange(selected ? null : option.value)}
          >
            {option.label}
          </button>
        );
      })}
      </div>
    </fieldset>
  );
}

const TEMPLATES: { code: string; title: string }[] = [
  { code: "BEBIDAS", title: "Busco proveedor de bebidas" },
  { code: "CAFES_INFUSIONES", title: "Café e infusiones para barra" },
  { code: "FRESCOS", title: "Pescado y marisco fresco" },
  { code: "CONGELADOS", title: "Congelados para cocina" },
  { code: "ALIMENTACION", title: "Alimentación seca y conservas" },
  { code: "LIMPIEZA", title: "Limpieza e higiene" },
];

export function NeedsPage() {
  const [needs, setNeeds] = useState<NeedResponse[]>([]);
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [categoryId, setCategoryId] = useState("");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [urgency, setUrgency] = useState<NeedUrgency | null>(null);
  const [monthlySpend, setMonthlySpend] = useState<MonthlySpend | null>(null);
  const [switchReason, setSwitchReason] = useState<SwitchReason | null>(null);
  const [volumeAmount, setVolumeAmount] = useState("");
  const [volumeUnit, setVolumeUnit] = useState<VolumeUnit | null>(null);
  const [deliveryFrequency, setDeliveryFrequency] = useState<DeliveryFrequency | null>(null);
  const [products, setProducts] = useState("");
  const categoryCode = categories.find((item) => item.id === categoryId)?.code;
  const unit = volumeUnit ?? defaultUnitFor(categoryCode);
  const amount = Number.parseInt(volumeAmount, 10);
  const preview = volumeLabel({
    volumeAmount: Number.isFinite(amount) && amount > 0 ? amount : null,
    volumeUnit: unit,
    deliveryFrequency,
  });
  const [error, setError] = useState<string | null>(null);

  async function load() {
    setNeeds(await api<NeedResponse[]>("/needs/me"));
  }

  useEffect(() => {
    Promise.all([
      api<CatalogItem[]>("/catalog/categories"),
      api<NeedResponse[]>("/needs/me").catch(() => [] as NeedResponse[]),
    ]).then(([items, list]) => {
      setCategories(items);
      setCategoryId((current) => current || items[0]?.id || "");
      setNeeds(list);
    });
  }, []);

  function applyTemplate(code: string, templateTitle: string) {
    const match = categories.find((item) => item.code === code);
    if (match) {
      setCategoryId(match.id);
    }
    setTitle(templateTitle);
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    try {
      const created = await api<NeedResponse>("/needs", {
        method: "POST",
        body: JSON.stringify({
          categoryId,
          title,
          description,
          urgency,
          monthlySpend,
          switchReason,
          volumeAmount: Number.isFinite(amount) && amount > 0 ? amount : null,
          volumeUnit: Number.isFinite(amount) && amount > 0 ? unit : null,
          deliveryFrequency,
          products,
        }),
      });
      await api(`/needs/${created.id}/activate`, { method: "POST" });
      setTitle("");
      setDescription("");
      setUrgency(null);
      setMonthlySpend(null);
      setSwitchReason(null);
      setVolumeAmount("");
      setVolumeUnit(null);
      setDeliveryFrequency(null);
      setProducts("");
      await load();
    } catch (err) {
      setError(err instanceof ApiError ? errorMessage(err, "Crea primero el perfil del negocio") : "Crea primero el perfil del negocio");
    }
  }

  async function closeNeed(id: string) {
    await api(`/needs/${id}/close`, { method: "POST" });
    await load();
  }

  return (
    <Page title="Necesidades" subtitle="Publica qué te falta. Solo las activas entran en el matching.">
      <Card>
        <h2 className="mb-4 font-serif text-xl font-semibold text-ink">Nueva necesidad</h2>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          <div>
            <p className="mb-2 text-sm font-semibold text-ink">Empieza con una plantilla</p>
            <div className="flex flex-wrap gap-2">
              {TEMPLATES.map((template) => (
                <button
                  key={template.code}
                  type="button"
                  className="rounded-full border border-line bg-surface-container px-3 py-1 text-xs font-medium text-ink hover:bg-surface-low"
                  onClick={() => applyTemplate(template.code, template.title)}
                >
                  {template.title}
                </button>
              ))}
            </div>
          </div>
          <Field label="Categoría">
            <select className={inputClass} value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </Field>
          <Field label="Qué necesitas">
            <input className={inputClass} value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Bebidas para terraza" />
          </Field>
          <div className="space-y-4 rounded-lg border border-line bg-surface-bright p-4">
            <div>
              <p className="text-sm font-semibold text-ink">Cuánto pedirías</p>
              <p className="mt-0.5 text-sm text-muted">
                Con cantidades, el proveedor sabe si le encajas y te llama con precio. Tu nombre y tu contacto siguen ocultos hasta que se acepte la conexión.
              </p>
            </div>
            <div className="grid grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)] gap-3">
              <Field label="Cantidad por pedido">
                <input
                  className={inputClass}
                  type="number"
                  inputMode="numeric"
                  min={1}
                  max={100000}
                  value={volumeAmount}
                  onChange={(e) => setVolumeAmount(e.target.value)}
                  placeholder="20"
                />
              </Field>
              <Field label="Unidad">
                <select className={inputClass} value={unit} onChange={(e) => setVolumeUnit(e.target.value as VolumeUnit)}>
                  {VOLUME_UNIT_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>{option.label}</option>
                  ))}
                </select>
              </Field>
            </div>
            <ChoiceChips label="¿Cada cuánto?" options={FREQUENCY_OPTIONS} value={deliveryFrequency} onChange={setDeliveryFrequency} />
            {preview && (
              <p className="flex items-center gap-1.5 rounded-lg bg-primary-fixed/50 px-3 py-2 text-sm font-semibold text-primary">
                <Icon name="inventory_2" className="!text-[18px]" />
                {preview}
              </p>
            )}
            <Field label="Productos o marcas">
              <input
                className={inputClass}
                maxLength={300}
                value={products}
                onChange={(e) => setProducts(e.target.value)}
                placeholder="Estrella Galicia de barril, refrescos, agua"
              />
            </Field>
            <ChoiceChips label="¿Para cuándo?" options={URGENCY_OPTIONS} value={urgency} onChange={setUrgency} />
            <ChoiceChips label="Compra mensual aproximada en esta categoría" options={SPEND_OPTIONS} value={monthlySpend} onChange={setMonthlySpend} />
            <ChoiceChips label="¿Por qué buscas proveedor?" options={SWITCH_REASON_OPTIONS} value={switchReason} onChange={setSwitchReason} />
            <Field label="Algo más (horario de reparto, formatos…)">
              <textarea
                className={`${inputClass} min-h-20`}
                maxLength={2000}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Reparto antes de las 11, barril de 30 L"
              />
            </Field>
          </div>
          <PrimaryButton type="submit">Publicar</PrimaryButton>
        </Form>
      </Card>
      {needs.length === 0 ? (
        <EmptyState title="Aún no hay necesidades">
          Di qué te falta (bebidas, congelados, limpieza…) y te mostramos quién reparte eso en tu zona. Si no aparece nadie, invita a tu proveedor.
        </EmptyState>
      ) : (
          <Card className="overflow-hidden p-0 md:p-0">
            {needs.map((need, index) => (
              <div
                key={need.id}
                className={`flex items-center justify-between gap-3 p-4 ${index < needs.length - 1 ? "border-b border-line" : ""}`}
              >
                <div>
                  <p className="text-sm font-semibold text-ink">{need.title || need.category.name}</p>
                  <p className="text-sm text-muted">{need.category.name}</p>
                  <NeedQualifiers need={need} />
                </div>
                <div className="flex items-center gap-3">
                  <Badge tone={need.status === "ACTIVE" ? "ok" : "neutral"}>{needStatusLabel(need.status)}</Badge>
                  {need.status === "ACTIVE" && (
                    <button type="button" className="text-sm font-semibold text-primary hover:underline" onClick={() => void closeNeed(need.id)}>
                      Cerrar
                    </button>
                  )}
                </div>
              </div>
            ))}
          </Card>
      )}
    </Page>
  );
}
