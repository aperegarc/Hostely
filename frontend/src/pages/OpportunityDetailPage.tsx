import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import type { CatalogSource, IntroductionTemplate, PublicOpportunity, WalletResponse } from "../api/types";
import { Icon } from "../components/Icon";
import { MailDeliveryNote } from "../components/MailDeliveryNote";
import { NeedQualifiers } from "../components/NeedQualifiers";
import { AuthImage } from "../components/AuthImage";
import { RatingPicker, RatingView } from "../components/RatingStars";
import {
  Badge,
  Card,
  ErrorBanner,
  Field,
  PrimaryButton,
  SecondaryButton,
  Skeleton,
  inputClass,
} from "../components/ui";
import { establishmentIcon } from "../lib/labels";

const OUTCOME_CHOICES = [
  ["WON", "Sí, es cliente"],
  ["LOST", "No ha salido"],
] as const;

export function OpportunityDetailPage() {
  const { id } = useParams();
  const [item, setItem] = useState<PublicOpportunity | null>(null);
  const [wallet, setWallet] = useState<WalletResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [reason, setReason] = useState<"GHOST" | "CLOSED" | "UNREACHABLE" | "OTHER">("GHOST");
  const [details, setDetails] = useState("");
  const [busy, setBusy] = useState(false);
  const [showReport, setShowReport] = useState(false);
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("");
  const [catalogSource, setCatalogSource] = useState<CatalogSource>("PROFILE");
  const [catalogFile, setCatalogFile] = useState<File | null>(null);
  const [saveAsDefault, setSaveAsDefault] = useState(false);
  const [template, setTemplate] = useState<IntroductionTemplate | null>(null);

  async function load() {
    if (!id) return;
    const [opportunity, credits, intro] = await Promise.all([
      api<PublicOpportunity>(`/distributor/opportunities/${id}`),
      api<WalletResponse>("/credits"),
      api<IntroductionTemplate>("/distributor/introductions/template").catch(() => null),
    ]);
    setItem(opportunity);
    setWallet(credits);
    if (intro) {
      setTemplate(intro);
      setSubject((current) => current || intro.subject);
      setBody((current) => current || intro.body);
    }
  }

  useEffect(() => {
    load().catch((err) => setError(errorMessage(err, "No encontrada")));
  }, [id]);

  async function acceptConnection() {
    if (!id) return;
    setError(null);
    setBusy(true);
    try {
      setItem(await api<PublicOpportunity>(`/leads/${id}/unlock`, { method: "POST" }));
      setWallet(await api<WalletResponse>("/credits"));
    } catch (err) {
      setError(errorMessage(err, "No se pudo aceptar la conexión"));
    } finally {
      setBusy(false);
    }
  }

  async function setOutcome(outcome: "WON" | "LOST" | null) {
    if (!id) return;
    setError(null);
    try {
      setItem(
        await api<PublicOpportunity>(`/distributor/opportunities/${id}/outcome`, {
          method: "POST",
          body: JSON.stringify({ outcome }),
        }),
      );
    } catch (err) {
      setError(errorMessage(err, "No se pudo guardar el resultado"));
    }
  }

  async function sendIntroduction() {
    if (!id) return;
    if (catalogSource === "UPLOAD" && !catalogFile) {
      setError("Elige un PDF para este envío o usa el catálogo del perfil.");
      return;
    }
    setError(null);
    setBusy(true);
    const data = new FormData();
    data.append("subject", subject);
    data.append("body", body);
    data.append("saveAsDefault", String(saveAsDefault));
    data.append("catalogSource", catalogSource);
    if (catalogFile && catalogSource === "UPLOAD") data.append("file", catalogFile);
    try {
      setItem(await api<PublicOpportunity>(`/distributor/introductions/${id}`, { method: "POST", body: data }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar el correo"));
    } finally {
      setBusy(false);
    }
  }

  async function reportBusiness() {
    if (!id) return;
    setError(null);
    setBusy(true);
    try {
      setItem(await api<PublicOpportunity>(`/distributor/opportunities/${id}/report`, {
        method: "POST",
        body: JSON.stringify({ reason, details: details.trim() || null }),
      }));
      setShowReport(false);
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar el reporte"));
    } finally {
      setBusy(false);
    }
  }

  async function rate(score: number) {
    if (!id) return;
    setError(null);
    setBusy(true);
    try {
      setItem(await api<PublicOpportunity>(`/distributor/opportunities/${id}/rating`, {
        method: "POST",
        body: JSON.stringify({ score }),
      }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo guardar la valoración"));
    } finally {
      setBusy(false);
    }
  }

  if (!item) {
    return (
      <div className="space-y-4">
        <ErrorBanner message={error} />
        {!error && <Skeleton className="h-40" />}
      </div>
    );
  }

  const cost = wallet?.unlockCost ?? 1;
  const remaining = wallet ? wallet.balance - cost : null;
  const title = item.tradeName || item.contact?.tradeName || `${item.establishmentType.name} · ${item.city}`;

  return (
    <div>
      <Link to="/app/opportunities" className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-muted hover:text-ink">
        <Icon name="arrow_back" className="text-lg" />
        Volver a Oportunidades
      </Link>
      <ErrorBanner message={error} />
      <div className="grid grid-cols-1 gap-8 md:grid-cols-12">
        <div className="space-y-6 md:col-span-8">
          <Card className="overflow-hidden p-0 md:p-0">
            {item.showcase?.hasCover && (
              <AuthImage
                path={`/distributor/opportunities/${item.id}/media/cover`}
                alt=""
                className="h-40 w-full object-cover md:h-52"
              />
            )}
            <div className="p-6 md:p-8">
            <div className="mb-6">
              <div className="mb-4 flex items-center gap-3">
                {item.showcase?.hasAvatar && (
                  <AuthImage
                    path={`/distributor/opportunities/${item.id}/media/avatar`}
                    alt=""
                    className="h-16 w-16 rounded-full object-cover"
                  />
                )}
                <span className="inline-flex items-center gap-1 rounded-full bg-surface-container px-2 py-1 text-xs font-medium text-muted">
                  <Icon name={establishmentIcon(item.establishmentType.code)} className="text-sm" />
                  {item.establishmentType.name}
                </span>
              </div>
              <h1 className="font-serif text-2xl font-bold tracking-tight text-ink md:text-[28px] md:leading-9">
                {item.unlocked ? title : `${item.establishmentType.name} · ${item.city}`}
              </h1>
              <p className="mt-2 flex items-center gap-2 text-muted">
                <Icon name="location_on" className="text-lg" />
                {item.city}{item.province ? `, ${item.province}` : ""}
              </p>
              <div className="mt-3">
                <RatingView rating={item.rating} />
              </div>
              {item.showcase?.bio && (
                <p className="mt-4 text-ink">{item.showcase.bio}</p>
              )}
            </div>
            {(item.showcase?.photoIds?.length ?? 0) > 0 && (
              <div className="mb-6 grid grid-cols-3 gap-1">
                {item.showcase!.photoIds.map((photoId) => (
                  <AuthImage
                    key={photoId}
                    path={`/distributor/opportunities/${item.id}/media/photos/${photoId}`}
                    alt=""
                    className="aspect-square w-full rounded-md object-cover"
                  />
                ))}
              </div>
            )}
            <h3 className="mb-4 border-b border-line pb-2 font-serif text-xl font-semibold text-ink">
              Necesidades actuales
            </h3>
            {item.needs.length === 0 ? (
              <p className="text-sm text-muted">No hay necesidades activas asociadas.</p>
            ) : (
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {item.needs.map((need) => (
                  <div key={need.id} className="flex items-start gap-3 rounded-lg border border-line bg-surface-bright p-4">
                    <Icon name="inventory_2" className="mt-1 text-primary" />
                    <div>
                      <h4 className="text-sm font-semibold text-ink">{need.title || need.category.name}</h4>
                      <p className="mt-1 text-sm text-muted">{need.category.name}</p>
                      {need.description && <p className="mt-1 text-sm text-muted">{need.description}</p>}
                      <NeedQualifiers need={need} detail />
                    </div>
                  </div>
                ))}
              </div>
            )}
            </div>
          </Card>
        </div>

        <div className="space-y-6 md:col-span-4">
          {!item.hosteleroInterested && !item.unlocked && (
            <Card className="text-center">
              <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-surface-container">
                <Icon name="lock" className="text-3xl text-muted" />
              </div>
              <h3 className="mb-2 font-serif text-xl font-semibold text-ink">Contacto oculto</h3>
              <p className="mb-4 text-sm text-muted">
                Este negocio encaja con tu zona, pero aún no ha mostrado interés. No se pueden gastar créditos aquí.
              </p>
              <div className="flex items-center justify-between rounded-lg border border-line bg-surface-bright px-4 py-3">
                <span className="text-sm text-muted">Saldo actual</span>
                <span className="inline-flex items-center gap-1 text-sm font-semibold">
                  <Icon name="toll" className="text-base" />
                  {wallet?.balance ?? "—"} créditos
                </span>
              </div>
            </Card>
          )}

          {item.hosteleroInterested && !item.unlocked && (
            <Card className="text-center">
              <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-wait-bg">
                <Icon name="lock" className="text-3xl text-wait" />
              </div>
              <h3 className="mb-2 font-serif text-xl font-semibold text-ink">Contacto oculto</h3>
              {item.otherProviders != null && (
                <p className="mb-3 text-sm font-semibold text-ink">
                  {item.otherProviders === 0
                    ? "Solo te lo ha pedido a ti."
                    : `Ha pedido contacto a ${item.otherProviders + 1} proveedores, tú incluido.`}
                </p>
              )}
              <p className="mb-6 text-sm text-muted">
                El hostelero pidió contacto.{" "}
                {cost === 0
                  ? "Tienes vitrina activa: aceptar no gasta créditos extra y veréis el teléfono y el email de ambos."
                  : `Si aceptas, gastarás ${cost} crédito${cost === 1 ? "" : "s"}${remaining != null ? ` (te quedarían ${remaining})` : ""} y veréis el teléfono y el email de ambos.`}
              </p>
              <PrimaryButton className="mb-4 w-full py-3" disabled={busy} onClick={acceptConnection}>
                <Icon name="key" className="text-lg" />
                Aceptar conexión{cost === 0 ? " · incluida en vitrina" : ` · ${cost} crédito${cost === 1 ? "" : "s"}`}
              </PrimaryButton>
              <div className="flex items-center justify-between rounded-lg border border-line bg-surface-bright px-4 py-3">
                <span className="text-sm text-muted">Saldo actual</span>
                <span className="inline-flex items-center gap-1 text-sm font-semibold">
                  <Icon name="toll" className="text-base" />
                  {wallet?.balance ?? "—"} créditos
                </span>
              </div>
            </Card>
          )}

          {item.contact && (
            <>
              <Card>
                <h3 className="mb-1 font-serif text-xl font-semibold text-ink">¿Se ha hecho cliente?</h3>
                <p className="mb-4 text-sm text-muted">
                  Solo lo ves tú. Nos sirve para mandarte las solicitudes que mejor convierten.
                </p>
                <div className="flex flex-wrap gap-2">
                  {OUTCOME_CHOICES.map(([value, label]) => {
                    const selected = item.outcome === value;
                    return (
                      <button
                        key={value}
                        type="button"
                        aria-pressed={selected}
                        className={`rounded-full border px-4 py-2 text-sm font-semibold ${
                          selected
                            ? "border-primary bg-primary text-white"
                            : "border-line bg-surface-container text-ink hover:bg-surface-low"
                        }`}
                        onClick={() => void setOutcome(selected ? null : value)}
                      >
                        {label}
                      </button>
                    );
                  })}
                </div>
              </Card>
              <Card>
                <div className="mb-6 flex items-center justify-between border-b border-line pb-4">
                  <h3 className="font-serif text-xl font-semibold text-ink">Contacto desbloqueado</h3>
                  <Badge tone="ok">
                    <Icon name="check_circle" className="mr-1 text-sm" />
                    Conectado
                  </Badge>
                </div>
                <div className="mb-6 space-y-4">
                  <ContactRow label="Nombre comercial" value={item.contact.tradeName} />
                  <ContactRow label="Nombre del responsable" value={item.contact.contactName} />
                  <div>
                    <span className="mb-1 block text-xs font-medium text-muted">Teléfono</span>
                    <a className="text-ink hover:text-primary" href={`tel:${item.contact.phone}`}>{item.contact.phone}</a>
                  </div>
                  <div>
                    <span className="mb-1 block text-xs font-medium text-muted">Email</span>
                    <a className="break-all text-ink hover:text-primary" href={`mailto:${item.contact.email}`}>{item.contact.email}</a>
                  </div>
                  {item.contact.address && <ContactRow label="Dirección" value={item.contact.address} />}
                </div>
                <div className="space-y-3">
                  <Field label="Asunto">
                    <input className={inputClass} maxLength={200} value={subject} onChange={(e) => setSubject(e.target.value)} />
                  </Field>
                  <Field label="Texto">
                    <textarea
                      className={`${inputClass} min-h-32`}
                      maxLength={8000}
                      value={body}
                      onChange={(e) => setBody(e.target.value)}
                    />
                  </Field>
                  <p className="text-xs text-muted">
                    Tokens: {"{nombre}"} {"{negocio}"} {"{empresa}"} {"{contacto}"} {"{telefono}"} {"{email}"} {"{catalogo}"}
                  </p>
                  <fieldset className="grid gap-2 text-sm text-ink">
                    <label className="flex items-start gap-2">
                      <input type="radio" checked={catalogSource === "PROFILE"} onChange={() => setCatalogSource("PROFILE")} />
                      <span>
                        PDF del escaparate
                        {template?.catalogAvailable ? ` (${template.catalogOriginalName || "catalogo.pdf"})` : " (si hay)"}
                      </span>
                    </label>
                    <label className="flex items-start gap-2">
                      <input type="radio" checked={catalogSource === "UPLOAD"} onChange={() => setCatalogSource("UPLOAD")} />
                      <span>Subir un PDF solo para este envío</span>
                    </label>
                    <label className="flex items-start gap-2">
                      <input type="radio" checked={catalogSource === "NONE"} onChange={() => setCatalogSource("NONE")} />
                      <span>Sin catálogo</span>
                    </label>
                  </fieldset>
                  {catalogSource === "UPLOAD" && (
                    <input
                      type="file"
                      accept="application/pdf,.pdf"
                      onChange={(event) => setCatalogFile(event.target.files?.[0] ?? null)}
                    />
                  )}
                  <label className="flex items-center gap-2 text-sm text-ink">
                    <input type="checkbox" checked={saveAsDefault} onChange={(e) => setSaveAsDefault(e.target.checked)} />
                    Guardar este texto como plantilla
                  </label>
                  <PrimaryButton className="w-full py-3" disabled={busy} onClick={sendIntroduction}>
                    <Icon name="send" className="text-lg" />
                    {item.introductionSent ? "Reenviar ficha y catálogo" : "Enviar ficha y catálogo"}
                  </PrimaryButton>
                  <Link className="block text-center text-sm font-semibold text-primary hover:underline" to={`/app/mail?matchId=${item.id}`}>
                    Enviar a varios o usar un grupo
                  </Link>
                  <div className="flex items-start gap-2 rounded-lg border border-line bg-surface-low p-3">
                    <Icon name="info" className="mt-0.5 text-base text-muted" />
                    <div className="text-xs text-muted">
                      El hostelero recibe este texto en su email, con reply-to a tu correo.
                      <MailDeliveryNote item={item} />
                    </div>
                  </div>
                </div>
              </Card>
              <Card>
                <p className="text-sm font-semibold text-ink">Valorar este negocio</p>
                <p className="mt-1 text-sm text-muted">Solo una nota de 1 a 5. No se publican opiniones ni nombres.</p>
                <div className="mt-2">
                  <RatingPicker value={item.myScore} disabled={busy} onChange={rate} />
                </div>
              </Card>
              {showReport || item.report ? (
                <GhostReportPanel
                  report={item.report}
                  reason={reason}
                  details={details}
                  busy={busy}
                  onReason={setReason}
                  onDetails={setDetails}
                  onSubmit={() => void reportBusiness()}
                />
              ) : (
                <button
                  type="button"
                  className="flex w-full items-center justify-center gap-2 rounded-xl border border-line bg-surface py-3 text-sm font-semibold text-ink shadow-soft transition-colors hover:border-danger hover:bg-danger-bg hover:text-danger"
                  onClick={() => setShowReport(true)}
                >
                  <Icon name="flag" className="text-lg" />
                  Reportar negocio
                </button>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
}

function ContactRow({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <span className="mb-1 block text-xs font-medium text-muted">{label}</span>
      <span className="text-ink">{value}</span>
    </div>
  );
}

const reportReasons = [
  { id: "GHOST" as const, label: "El negocio no existe o es fantasma" },
  { id: "CLOSED" as const, label: "Está cerrado o ya no opera" },
  { id: "UNREACHABLE" as const, label: "El teléfono o el email no sirven" },
  { id: "OTHER" as const, label: "Otro motivo" },
];

function GhostReportPanel({
  report,
  reason,
  details,
  busy,
  onReason,
  onDetails,
  onSubmit,
}: {
  report?: PublicOpportunity["report"];
  reason: "GHOST" | "CLOSED" | "UNREACHABLE" | "OTHER";
  details: string;
  busy: boolean;
  onReason: (value: "GHOST" | "CLOSED" | "UNREACHABLE" | "OTHER") => void;
  onDetails: (value: string) => void;
  onSubmit: () => void;
}) {
  if (report?.status === "OPEN") {
    return (
      <div className="rounded-xl border border-wait/20 bg-wait-bg p-4">
        <p className="text-sm font-semibold text-wait">Reporte enviado</p>
        <p className="mt-1 text-sm text-muted">
          Un administrador lo revisará. Si confirma que el negocio no es real, te devolverá el crédito.
        </p>
      </div>
    );
  }
  if (report?.status === "ACCEPTED") {
    return (
      <div className="rounded-xl border border-ok/20 bg-ok-bg p-4">
        <p className="text-sm font-semibold text-ok">Crédito devuelto</p>
        <p className="mt-1 text-sm text-muted">
          Confirmamos el reporte. El crédito de esta conexión ya está otra vez en tu saldo.
        </p>
      </div>
    );
  }
  if (report?.status === "REJECTED") {
    return (
      <div className="rounded-xl border border-line bg-surface-low p-4">
        <p className="text-sm font-semibold text-ink">Reporte no admitido</p>
        <p className="mt-1 text-sm text-muted">
          Tras revisarlo no se devolvió el crédito. Si el contacto sigue fallando, escríbenos por otro canal.
        </p>
      </div>
    );
  }
  return (
    <div className="rounded-xl border border-line bg-surface p-4 shadow-soft">
      <p className="text-sm font-semibold text-ink">Reportar este negocio</p>
      <p className="mt-1 text-sm text-muted">
        Si es un local fantasma, está cerrado o el contacto no sirve, avísanos. Un administrador puede devolverte el crédito.
      </p>
      <fieldset className="mt-3 grid gap-2">
        {reportReasons.map((option) => (
          <label key={option.id} className="flex items-start gap-2 text-sm text-ink">
            <input
              type="radio"
              name="report-reason"
              className="mt-0.5"
              checked={reason === option.id}
              onChange={() => onReason(option.id)}
            />
            <span>{option.label}</span>
          </label>
        ))}
      </fieldset>
      <div className="mt-3">
        <Field label="Detalle (opcional)">
          <textarea
            className={`${inputClass} min-h-20`}
            maxLength={500}
            value={details}
            onChange={(event) => onDetails(event.target.value)}
            placeholder="Qué comprobaste: dirección, teléfono, horario…"
          />
        </Field>
      </div>
      <div className="mt-3">
        <SecondaryButton disabled={busy} onClick={onSubmit}>Enviar reporte</SecondaryButton>
      </div>
    </div>
  );
}
