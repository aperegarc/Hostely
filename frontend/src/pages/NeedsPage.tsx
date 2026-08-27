import { useEffect, useState, type FormEvent } from "react";
import { api, ApiError } from "../api/client";
import type { CatalogItem, NeedResponse } from "../api/types";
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
import { needStatusLabel } from "../lib/labels";

export function NeedsPage() {
  const [needs, setNeeds] = useState<NeedResponse[]>([]);
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [categoryId, setCategoryId] = useState("");
  const [title, setTitle] = useState("");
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

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    try {
      const created = await api<NeedResponse>("/needs", {
        method: "POST",
        body: JSON.stringify({ categoryId, title }),
      });
      await api(`/needs/${created.id}/activate`, { method: "POST" });
      setTitle("");
      await load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Crea primero el perfil del negocio");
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
          <PrimaryButton type="submit">Publicar</PrimaryButton>
        </Form>
      </Card>
      {needs.length === 0 ? (
        <EmptyState title="Aún no hay necesidades">
          Di qué te falta (bebidas, congelados, limpieza…) y te mostramos quién reparte eso en tu zona.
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
