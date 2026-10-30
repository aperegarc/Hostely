import { useEffect, useState, type FormEvent } from "react";
import { api, errorMessage } from "../api/client";
import type { CatalogItem, PromotionItem, WalletResponse } from "../api/types";
import { AuthImage } from "../components/AuthImage";
import { Badge, Card, EmptyState, ErrorBanner, Field, Page, PrimaryButton, SecondaryButton, Skeleton, inputClass } from "../components/ui";

export function AdsPage() {
  const [wallet, setWallet] = useState<WalletResponse | null>(null);
  const [items, setItems] = useState<PromotionItem[] | null>(null);
  const [categories, setCategories] = useState<CatalogItem[]>([]);
  const [headline, setHeadline] = useState("");
  const [body, setBody] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function load() {
    const [nextWallet, nextItems, profile] = await Promise.all([
      api<WalletResponse>("/credits"),
      api<PromotionItem[]>("/distributor/promotions"),
      api<{ categories: CatalogItem[] }>("/distributors/me").catch(() => ({ categories: [] as CatalogItem[] })),
    ]);
    setWallet(nextWallet);
    setItems(nextItems);
    setCategories(profile.categories);
  }

  useEffect(() => {
    load().catch(() => {
      setWallet(null);
      setItems([]);
    });
  }, []);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setBusy(true);
    const data = new FormData();
    data.append("headline", headline.trim());
    if (body.trim()) data.append("body", body.trim());
    if (categoryId) data.append("categoryId", categoryId);
    if (file) data.append("file", file);
    try {
      await api("/distributor/promotions", { method: "POST", body: data });
      setHeadline("");
      setBody("");
      setFile(null);
      await load();
    } catch (err) {
      setError(errorMessage(err, "No se pudo publicar la vitrina"));
    } finally {
      setBusy(false);
    }
  }

  async function pause(id: string) {
    setError(null);
    try {
      await api(`/distributor/promotions/${id}/pause`, { method: "POST" });
      await load();
    } catch (err) {
      setError(errorMessage(err, "No se pudo pausar"));
    }
  }

  if (!items) {
    return <Skeleton className="h-40" />;
  }

  const cost = wallet?.adCost ?? 10;
  const days = wallet?.adDurationDays ?? 7;
  const live = items.find((item) => item.live);

  return (
    <Page
      title="Vitrina destacada"
      subtitle={`Los hosteleros de tu zona ven la oferta (foto, titular y texto), no tu nombre, teléfono ni email: no pongas tu marca ni tu logo en la foto. Si te piden contacto durante estos ${days} días, aceptar la conexión no gasta el crédito de 1 cliente: ya está incluido en la vitrina.`}
    >
      <Card>
        <p className="text-sm text-muted">
          Saldo: <strong className="text-ink">{wallet?.balance ?? "—"}</strong> · Publicar cuesta{" "}
          <strong className="text-ink">{cost} créditos</strong> y dura {days} días.
          {wallet?.featuredUnlocksFree
            ? " Ahora mismo las nuevas conexiones salen a 0 créditos."
            : " Mientras esté activa, aceptar solicitudes no cobra el crédito de conexión."}
        </p>
      </Card>
      <Card>
        <h2 className="mb-4 font-serif text-xl font-semibold text-ink">Nueva vitrina</h2>
        <form className="grid gap-4" onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          <Field label="Titular">
            <input
              className={inputClass}
              maxLength={80}
              value={headline}
              onChange={(e) => setHeadline(e.target.value)}
              placeholder="Cerveza de temporada para terraza"
              required
            />
          </Field>
          <Field label="Texto">
            <textarea
              className={`${inputClass} min-h-24`}
              maxLength={280}
              value={body}
              onChange={(e) => setBody(e.target.value)}
              placeholder="Qué ofreces esta semana. No pongas teléfono ni email: el contacto solo se ve al conectar en Hostely."
            />
          </Field>
          <Field label="Categoría (opcional)">
            <select className={inputClass} value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
              <option value="">Todas las de tu zona</option>
              {categories.map((item) => (
                <option key={item.id} value={item.id}>{item.name}</option>
              ))}
            </select>
          </Field>
          <Field label="Foto">
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={(e) => setFile(e.target.files?.[0] ?? null)}
            />
          </Field>
          <PrimaryButton type="submit" disabled={busy || Boolean(live)}>
            Publicar · {cost} créditos
          </PrimaryButton>
          {live && (
            <p className="text-sm text-muted">Ya tienes una vitrina activa. Páusala o espera a que caduque para publicar otra.</p>
          )}
        </form>
      </Card>
      {items.length === 0 ? (
        <EmptyState title="Aún no has destacado nada">
          Publica una vitrina para aparecer en el inicio de los hosteleros de tu zona.
        </EmptyState>
      ) : (
        <div className="grid gap-4">
          {items.map((item) => (
            <Card key={item.id}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="mb-2 flex items-center gap-2">
                    <h3 className="font-serif text-lg font-semibold text-ink">{item.headline}</h3>
                    <Badge tone={item.live ? "ok" : "neutral"}>{item.live ? "En vitrina" : item.status === "PAUSED" ? "Pausada" : "Caducada"}</Badge>
                  </div>
                  {item.body && <p className="text-sm text-muted">{item.body}</p>}
                  <p className="mt-2 text-xs text-muted">
                    {item.creditsSpent} créditos · hasta {new Date(item.endsAt).toLocaleDateString("es-ES")}
                    {item.category ? ` · ${item.category.name}` : ""}
                  </p>
                </div>
                {item.live && (
                  <SecondaryButton onClick={() => void pause(item.id)}>Pausar</SecondaryButton>
                )}
              </div>
              {item.hasImage && (
                <AuthImage
                  path={`/distributor/promotions/${item.id}/image`}
                  alt=""
                  className="mt-4 h-40 w-full rounded-lg object-cover"
                />
              )}
            </Card>
          ))}
        </div>
      )}
    </Page>
  );
}
