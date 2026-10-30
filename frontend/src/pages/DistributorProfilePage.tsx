import { useEffect, useState, type FormEvent } from "react";
import { api, errorMessage } from "../api/client";
import type { CatalogItem, DayOfWeek, DistributorResponse, LeadTime, ProductItem } from "../api/types";
import { DAY_OPTIONS, LEAD_TIME_OPTIONS } from "../lib/labels";
import { AccountPrivacyCard } from "../components/AccountPrivacyCard";
import { CatalogPreview } from "../components/CatalogPreview";
import { Card, ErrorBanner, Field, Form, Page, PrimaryButton, inputClass } from "../components/ui";

export function DistributorProfilePage() {
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [types, setTypes] = useState<CatalogItem[]>([]);
  const [products, setProducts] = useState<ProductItem[]>([]);
  const [profile, setProfile] = useState<DistributorResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);
  const [productName, setProductName] = useState("");
  const [productCategoryId, setProductCategoryId] = useState("");
  const [form, setForm] = useState({
    companyName: "",
    contactName: "",
    phone: "",
    email: "",
    city: "",
    province: "",
    commercialDescription: "",
    acceptingOpportunities: true,
    catalogPdfPublic: true,
    categoryIds: [] as string[],
    establishmentTypeIds: [] as string[],
    deliveryDays: [] as DayOfWeek[],
    minOrderEuros: "",
    leadTime: "" as LeadTime | "",
  });

  function applyProfile(next: DistributorResponse) {
    setProfile(next);
    setForm({
      companyName: next.companyName,
      contactName: next.contactName,
      phone: next.phone,
      email: next.email,
      city: next.city ?? "",
      province: next.province ?? "",
      commercialDescription: next.commercialDescription ?? "",
      acceptingOpportunities: next.acceptingOpportunities,
      catalogPdfPublic: next.catalogPdfPublic,
      categoryIds: next.categories.map((c) => c.id),
      establishmentTypeIds: next.establishmentTypes.map((t) => t.id),
      deliveryDays: next.deliveryDays ?? [],
      minOrderEuros: next.minOrderEuros == null ? "" : String(next.minOrderEuros),
      leadTime: next.leadTime ?? "",
    });
  }

  useEffect(() => {
    Promise.all([
      api<CatalogItem[]>("/catalog/categories"),
      api<CatalogItem[]>("/catalog/establishment-types"),
    ]).then(([cats, est]) => {
      setCategories(cats);
      setTypes(est);
      setProductCategoryId(cats[0]?.id ?? "");
    });
    api<DistributorResponse>("/distributors/me")
      .then(applyProfile)
      .catch(() => undefined);
    api<ProductItem[]>("/distributors/me/products")
      .then(setProducts)
      .catch(() => setProducts([]));
  }, []);

  function toggle(list: string[], id: string): string[] {
    return list.includes(id) ? list.filter((x) => x !== id) : [...list, id];
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setSaved(false);
    if (form.categoryIds.length === 0) {
      setError("Marca al menos una categoría de lo que vendes.");
      return;
    }
    if (form.establishmentTypeIds.length === 0) {
      setError("Marca al menos un tipo de establecimiento al que sirves.");
      return;
    }
    try {
      const next = await api<DistributorResponse>("/distributors/me", {
        method: "PUT",
        body: JSON.stringify({
          ...form,
          companyName: form.companyName.trim(),
          contactName: form.contactName.trim(),
          phone: form.phone.trim(),
          email: form.email.trim().toLowerCase(),
          city: form.city.trim(),
          province: form.province.trim(),
          commercialDescription: form.commercialDescription.trim(),
          minOrderEuros: form.minOrderEuros.trim() === "" ? null : Number.parseInt(form.minOrderEuros, 10),
          leadTime: form.leadTime || null,
        }),
      });
      applyProfile(next);
      setSaved(true);
    } catch (err) {
      setError(errorMessage(err, "No se pudo guardar"));
    }
  }

  async function uploadCatalog(file: File) {
    setError(null);
    const data = new FormData();
    data.append("file", file);
    data.append("publicCatalog", String(form.catalogPdfPublic));
    try {
      applyProfile(await api<DistributorResponse>("/distributors/me/catalog", { method: "POST", body: data }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo subir el catálogo"));
    }
  }

  async function removeCatalog() {
    setError(null);
    try {
      applyProfile(await api<DistributorResponse>("/distributors/me/catalog", { method: "DELETE" }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo eliminar el catálogo"));
    }
  }

  async function addProduct(event: FormEvent) {
    event.preventDefault();
    if (!productName.trim() || !productCategoryId) return;
    try {
      const created = await api<ProductItem>("/distributors/me/products", {
        method: "POST",
        body: JSON.stringify({ name: productName.trim(), categoryId: productCategoryId }),
      });
      setProducts((current) => [...current, created].sort((a, b) => a.name.localeCompare(b.name)));
      setProductName("");
    } catch (err) {
      setError(errorMessage(err, "No se pudo añadir el producto"));
    }
  }

  async function removeProduct(id: string) {
    try {
      await api(`/distributors/me/products/${id}`, { method: "DELETE" });
      setProducts((current) => current.filter((item) => item.id !== id));
    } catch (err) {
      setError(errorMessage(err, "No se pudo eliminar el producto"));
    }
  }

  return (
    <Page title="Tu escaparate" subtitle="Así te ven los hosteleros: sin tu nombre ni tu contacto hasta que aceptas una conexión. Compiten tus condiciones, no tu marca.">
      <Card>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          {saved && <p className="rounded-md bg-ok-bg px-3 py-2 text-sm text-ok">Perfil guardado.</p>}
          <Field label="Empresa">
            <input className={inputClass} value={form.companyName} onChange={(e) => setForm({ ...form, companyName: e.target.value })} required />
          </Field>
          <Field label="Descripción comercial">
            <textarea
              className={`${inputClass} min-h-28`}
              maxLength={1000}
              value={form.commercialDescription}
              onChange={(e) => setForm({ ...form, commercialDescription: e.target.value })}
              placeholder="Qué vendes, a quién atiendes y por qué un hostelero debería avisarte. No pongas el nombre de la empresa: lo ocultamos hasta que conectéis."
            />
          </Field>
          <fieldset className="space-y-3 rounded-lg border border-line bg-surface-bright p-4">
            <legend className="px-1 text-sm font-semibold text-ink">Cómo repartes</legend>
            <p className="text-sm text-muted">Es lo que el hostelero compara antes de pedirte contacto.</p>
            <div>
              <p className="mb-1.5 text-sm text-muted">Días de reparto</p>
              <div className="grid max-w-sm grid-cols-7 gap-1.5">
                {DAY_OPTIONS.map((day) => {
                  const on = form.deliveryDays.includes(day.value);
                  return (
                    <button
                      key={day.value}
                      type="button"
                      aria-pressed={on}
                      aria-label={day.label}
                      onClick={() =>
                        setForm({
                          ...form,
                          deliveryDays: on
                            ? form.deliveryDays.filter((d) => d !== day.value)
                            : [...form.deliveryDays, day.value],
                        })
                      }
                      className={`h-10 rounded-lg text-sm font-semibold ${
                        on ? "bg-primary text-white" : "border border-line bg-surface text-muted"
                      }`}
                    >
                      {day.short}
                    </button>
                  );
                })}
              </div>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <Field label="Pedido mínimo (€)">
                <input
                  className={inputClass}
                  type="number"
                  inputMode="numeric"
                  min={0}
                  max={100000}
                  value={form.minOrderEuros}
                  onChange={(e) => setForm({ ...form, minOrderEuros: e.target.value })}
                  placeholder="0 si no hay mínimo"
                />
              </Field>
              <Field label="Plazo de entrega">
                <select
                  className={inputClass}
                  value={form.leadTime}
                  onChange={(e) => setForm({ ...form, leadTime: e.target.value as LeadTime | "" })}
                >
                  <option value="">Sin indicar</option>
                  {LEAD_TIME_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>{option.label}</option>
                  ))}
                </select>
              </Field>
            </div>
          </fieldset>
          <Field label="Contacto">
            <input className={inputClass} value={form.contactName} onChange={(e) => setForm({ ...form, contactName: e.target.value })} required />
          </Field>
          <Field label="Teléfono">
            <input className={inputClass} value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} required />
          </Field>
          <Field label="Email">
            <input className={inputClass} type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
          </Field>
          <Field label="Ciudad">
            <input className={inputClass} value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
          </Field>
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={form.acceptingOpportunities}
              onChange={(e) => setForm({ ...form, acceptingOpportunities: e.target.checked })}
            />
            Acepto nuevas oportunidades
          </label>
          <fieldset className="space-y-2">
            <legend className="text-sm font-semibold text-muted">Categorías que vendo</legend>
            <div className="grid gap-2 md:grid-cols-2">
              {categories.map((c) => (
                <label key={c.id} className="flex items-center gap-2 text-sm">
                  <input
                    type="checkbox"
                    checked={form.categoryIds.includes(c.id)}
                    onChange={() => setForm({ ...form, categoryIds: toggle(form.categoryIds, c.id) })}
                  />
                  {c.name}
                </label>
              ))}
            </div>
          </fieldset>
          <fieldset className="space-y-2">
            <legend className="text-sm font-semibold text-muted">Tipos de establecimiento</legend>
            <div className="grid gap-2 md:grid-cols-2">
              {types.map((t) => (
                <label key={t.id} className="flex items-center gap-2 text-sm">
                  <input
                    type="checkbox"
                    checked={form.establishmentTypeIds.includes(t.id)}
                    onChange={() => setForm({ ...form, establishmentTypeIds: toggle(form.establishmentTypeIds, t.id) })}
                  />
                  {t.name}
                </label>
              ))}
            </div>
          </fieldset>
          <PrimaryButton type="submit">Guardar perfil</PrimaryButton>
        </Form>
      </Card>

      <Card>
        <h2 className="font-serif text-lg font-semibold">Catálogo PDF</h2>
        <p className="mt-1 text-sm text-muted">
          Lleva tu marca, así que el hostelero lo ve cuando aceptas la conexión. Antes ve tus categorías, productos y condiciones de reparto.
        </p>
        <div className="mt-4 flex flex-wrap items-center gap-3">
          <label className="rounded-md border border-line px-4 py-2 text-sm">
            {profile?.catalogAvailable ? "Sustituir PDF" : "Subir PDF"}
            <input
              type="file"
              accept="application/pdf,.pdf"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) void uploadCatalog(file);
                e.target.value = "";
              }}
            />
          </label>
          {profile?.catalogAvailable && (
            <button type="button" className="text-sm font-semibold text-primary underline" onClick={() => void removeCatalog()}>
              Quitar catálogo
            </button>
          )}
        </div>
        {profile?.catalogAvailable && (
          <div className="mt-4">
            <CatalogPreview distributorId={profile.id} filename={profile.catalogOriginalName} />
          </div>
        )}
      </Card>

      <Card>
        <h2 className="font-serif text-lg font-semibold">Productos</h2>
        <p className="mt-1 text-sm text-muted">Aparecen en tu escaparate para que el hostelero sepa qué ofreces. No entran en el matching.</p>
        <form className="mt-4 flex flex-wrap gap-2" onSubmit={addProduct}>
          <input
            className={`${inputClass} max-w-xs`}
            value={productName}
            onChange={(e) => setProductName(e.target.value)}
            placeholder="Nombre del producto"
          />
          <select
            className={`${inputClass} max-w-xs`}
            value={productCategoryId}
            onChange={(e) => setProductCategoryId(e.target.value)}
          >
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
          <PrimaryButton type="submit">Añadir</PrimaryButton>
        </form>
        <ul className="mt-4 grid gap-2">
          {products.map((product) => (
            <li key={product.id} className="flex items-center justify-between text-sm">
              <span>
                {product.name}
                <span className="text-muted"> · {product.category.name}</span>
              </span>
              <button type="button" className="underline" onClick={() => void removeProduct(product.id)}>
                Quitar
              </button>
            </li>
          ))}
          {products.length === 0 && <li className="text-sm text-muted">Todavía no hay productos.</li>}
        </ul>
      </Card>
      <AccountPrivacyCard />
    </Page>
  );
}
