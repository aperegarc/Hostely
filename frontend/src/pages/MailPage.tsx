import { useEffect, useMemo, useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import type {
  CatalogSource,
  ConnectedClient,
  IntroductionBatch,
  IntroductionTemplate,
  MailingGroup,
} from "../api/types";
import { Icon } from "../components/Icon";
import {
  Badge,
  Card,
  EmptyState,
  ErrorBanner,
  Field,
  Page,
  PrimaryButton,
  SecondaryButton,
  Skeleton,
  inputClass,
} from "../components/ui";

const PLACEHOLDERS = [
  { token: "{nombre}", label: "Nombre" },
  { token: "{negocio}", label: "Negocio" },
  { token: "{empresa}", label: "Tu empresa" },
  { token: "{contacto}", label: "Tu nombre" },
  { token: "{telefono}", label: "Tu teléfono" },
  { token: "{email}", label: "Tu email" },
  { token: "{catalogo}", label: "Línea del PDF" },
] as const;

export function MailPage() {
  const [params] = useSearchParams();
  const preselected = params.get("matchId");
  const [template, setTemplate] = useState<IntroductionTemplate | null>(null);
  const [recipients, setRecipients] = useState<ConnectedClient[] | null>(null);
  const [groups, setGroups] = useState<MailingGroup[]>([]);
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("");
  const [saveAsDefault, setSaveAsDefault] = useState(false);
  const [catalogSource, setCatalogSource] = useState<CatalogSource>("PROFILE");
  const [file, setFile] = useState<File | null>(null);
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [groupId, setGroupId] = useState("");
  const [newGroupName, setNewGroupName] = useState("");
  const [zoneFilter, setZoneFilter] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [inbox, setInbox] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function load() {
    const [nextTemplate, nextRecipients, nextGroups] = await Promise.all([
      api<IntroductionTemplate>("/distributor/introductions/template"),
      api<ConnectedClient[]>("/distributor/introductions/recipients"),
      api<MailingGroup[]>("/distributor/mailing-groups"),
    ]);
    setTemplate(nextTemplate);
    setRecipients(nextRecipients);
    setGroups(nextGroups);
    setSubject((current) => current || nextTemplate.subject);
    setBody((current) => current || nextTemplate.body);
    setSelected((current) => {
      if (current.size > 0) return current;
      if (preselected && nextRecipients.some((item) => item.matchId === preselected)) {
        return new Set([preselected]);
      }
      return current;
    });
  }

  useEffect(() => {
    load().catch((err) => setError(errorMessage(err, "No se pudo cargar el correo")));
  }, [preselected]);

  const zones = useMemo(() => {
    const names = new Set<string>();
    for (const item of recipients ?? []) {
      if (item.coverageAreaName) names.add(item.coverageAreaName);
    }
    return [...names].sort();
  }, [recipients]);

  const visible = (recipients ?? []).filter(
    (item) => !zoneFilter || item.coverageAreaName === zoneFilter
  );
  const activeGroup = groups.find((group) => group.id === groupId) ?? null;

  async function saveTemplate() {
    setError(null);
    setNotice(null);
    setBusy(true);
    try {
      const saved = await api<IntroductionTemplate>("/distributor/introductions/template", {
        method: "PUT",
        body: JSON.stringify({ subject, body }),
      });
      setTemplate(saved);
      setNotice("Plantilla guardada. Los envíos rápidos usarán este texto.");
    } catch (err) {
      setError(errorMessage(err, "No se pudo guardar la plantilla"));
    } finally {
      setBusy(false);
    }
  }

  async function createGroup(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setBusy(true);
    try {
      const created = await api<MailingGroup>("/distributor/mailing-groups", {
        method: "POST",
        body: JSON.stringify({ name: newGroupName.trim() }),
      });
      setNewGroupName("");
      setGroups((current) => [...current, created].sort((a, b) => a.name.localeCompare(b.name, "es")));
      setGroupId(created.id);
    } catch (err) {
      setError(errorMessage(err, "No se pudo crear el grupo"));
    } finally {
      setBusy(false);
    }
  }

  async function addSelectedToGroup() {
    if (!groupId || selected.size === 0) return;
    setError(null);
    setBusy(true);
    try {
      const updated = await api<MailingGroup>(`/distributor/mailing-groups/${groupId}/members`, {
        method: "POST",
        body: JSON.stringify({ matchIds: [...selected] }),
      });
      setGroups((current) => current.map((group) => (group.id === updated.id ? updated : group)));
    } catch (err) {
      setError(errorMessage(err, "No se pudo añadir al grupo"));
    } finally {
      setBusy(false);
    }
  }

  async function removeFromGroup(matchId: string) {
    if (!groupId) return;
    setError(null);
    try {
      const updated = await api<MailingGroup>(`/distributor/mailing-groups/${groupId}/members/${matchId}`, {
        method: "DELETE",
      });
      setGroups((current) => current.map((group) => (group.id === updated.id ? updated : group)));
    } catch (err) {
      setError(errorMessage(err, "No se pudo quitar del grupo"));
    }
  }

  async function deleteGroup() {
    if (!groupId) return;
    setError(null);
    setBusy(true);
    try {
      await api(`/distributor/mailing-groups/${groupId}`, { method: "DELETE" });
      setGroups((current) => current.filter((group) => group.id !== groupId));
      setGroupId("");
    } catch (err) {
      setError(errorMessage(err, "No se pudo eliminar el grupo"));
    } finally {
      setBusy(false);
    }
  }

  async function send() {
    if (catalogSource === "UPLOAD" && !file) {
      setError("Elige un PDF para este envío o usa el catálogo del perfil.");
      return;
    }
    if (!groupId && selected.size === 0) {
      setError("Marca negocios o elige un grupo.");
      return;
    }
    setError(null);
    setNotice(null);
    setBusy(true);
    const data = new FormData();
    selected.forEach((id) => data.append("matchIds", id));
    if (groupId) data.append("groupId", groupId);
    data.append("subject", subject);
    data.append("body", body);
    data.append("saveAsDefault", String(saveAsDefault));
    data.append("catalogSource", catalogSource);
    if (file && catalogSource === "UPLOAD") data.append("file", file);
    try {
      const result = await api<IntroductionBatch>("/distributor/introductions", { method: "POST", body: data });
      setInbox(result.mail?.localCapture ? result.mail.inboxUrl || "http://localhost:8025" : null);
      setNotice(
        result.failed === 0
          ? `Enviado a ${result.sent} negocio${result.sent === 1 ? "" : "s"}.`
          : `Enviado a ${result.sent}. Fallaron ${result.failed}.`
      );
      await load();
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar el correo"));
    } finally {
      setBusy(false);
    }
  }

  function insertToken(token: string) {
    setBody((current) => current + (current.endsWith(" ") || current.length === 0 ? token : ` ${token}`));
  }

  function toggle(matchId: string) {
    setSelected((current) => {
      const next = new Set(current);
      if (next.has(matchId)) next.delete(matchId);
      else next.add(matchId);
      return next;
    });
  }

  if (!template || !recipients) {
    return (
      <div className="space-y-4">
        <ErrorBanner message={error} />
        {!error && <Skeleton className="h-40" />}
      </div>
    );
  }

  return (
    <Page
      title="Correos a clientes"
      subtitle="Edita el texto, envía a varios locales a la vez y agrupa por zona o catálogo. Cada negocio recibe su propio correo: no ven a los demás."
    >
      <ErrorBanner message={error} />
      {notice && (
        <div className="rounded-xl border border-ok/20 bg-ok-bg p-4 text-sm text-ok">
          {notice}
          {inbox && (
            <>
              {" "}
              <a className="font-semibold underline" href={inbox} target="_blank" rel="noreferrer">
                Abrir Mailpit (correo local)
              </a>
            </>
          )}
        </div>
      )}

      <Card>
        <h2 className="mb-1 font-serif text-xl font-semibold text-ink">Texto del correo</h2>
        <p className="mb-4 text-sm text-muted">
          Los tokens se sustituyen en cada envío. Guarda la plantilla para los envíos rápidos desde Oportunidades.
        </p>
        <div className="mb-3 flex flex-wrap gap-2">
          {PLACEHOLDERS.map((item) => (
            <button
              key={item.token}
              type="button"
              className="rounded-full border border-line px-2 py-1 text-xs font-medium text-muted hover:border-primary hover:text-primary"
              onClick={() => insertToken(item.token)}
            >
              {item.label}
            </button>
          ))}
        </div>
        <div className="grid gap-4">
          <Field label="Asunto">
            <input className={inputClass} maxLength={200} value={subject} onChange={(e) => setSubject(e.target.value)} />
          </Field>
          <Field label="Cuerpo">
            <textarea
              className={`${inputClass} min-h-48 font-mono text-sm`}
              maxLength={8000}
              value={body}
              onChange={(e) => setBody(e.target.value)}
            />
          </Field>
          <label className="flex items-center gap-2 text-sm text-ink">
            <input type="checkbox" checked={saveAsDefault} onChange={(e) => setSaveAsDefault(e.target.checked)} />
            Guardar este texto como plantilla al enviar
          </label>
          <SecondaryButton disabled={busy} onClick={() => void saveTemplate()}>
            Guardar plantilla ahora
          </SecondaryButton>
        </div>
      </Card>

      <Card>
        <h2 className="mb-1 font-serif text-xl font-semibold text-ink">Grupos</h2>
        <p className="mb-4 text-sm text-muted">
          Útil si tienes un catálogo para una zona y otro para otra. Añade locales conectados y envía al grupo con el PDF que toque.
        </p>
        <form className="mb-4 flex flex-wrap gap-2" onSubmit={(event) => void createGroup(event)}>
          <input
            className={`${inputClass} max-w-xs`}
            placeholder="Nombre del grupo, p. ej. Vinos Pontevedra"
            value={newGroupName}
            onChange={(e) => setNewGroupName(e.target.value)}
          />
          <SecondaryButton type="submit" disabled={busy || !newGroupName.trim()}>
            Crear grupo
          </SecondaryButton>
        </form>
        {groups.length > 0 && (
          <Field label="Grupo activo">
            <select className={inputClass} value={groupId} onChange={(e) => setGroupId(e.target.value)}>
              <option value="">Ninguno (solo los marcados abajo)</option>
              {groups.map((group) => (
                <option key={group.id} value={group.id}>
                  {group.name} ({group.memberCount})
                </option>
              ))}
            </select>
          </Field>
        )}
        {activeGroup && (
          <div className="mt-4 space-y-2">
            <div className="flex flex-wrap gap-2">
              <SecondaryButton disabled={busy || selected.size === 0} onClick={() => void addSelectedToGroup()}>
                Añadir marcados al grupo
              </SecondaryButton>
              <SecondaryButton disabled={busy} onClick={() => void deleteGroup()}>
                Eliminar grupo
              </SecondaryButton>
            </div>
            {activeGroup.members.length === 0 ? (
              <p className="text-sm text-muted">Este grupo está vacío. Marca negocios abajo y añádelos.</p>
            ) : (
              <ul className="divide-y divide-line rounded-xl border border-line">
                {activeGroup.members.map((member) => (
                  <li key={member.matchId} className="flex items-center justify-between gap-3 px-3 py-2 text-sm">
                    <span>
                      <strong className="text-ink">{member.tradeName}</strong>
                      <span className="text-muted"> · {member.city}</span>
                    </span>
                    <button type="button" className="text-sm font-semibold text-danger" onClick={() => void removeFromGroup(member.matchId)}>
                      Quitar
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}
      </Card>

      <Card>
        <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
          <div>
            <h2 className="font-serif text-xl font-semibold text-ink">Destinatarios</h2>
            <p className="text-sm text-muted">Solo negocios cuya conexión ya aceptaste.</p>
          </div>
          {zones.length > 0 && (
            <select className={`${inputClass} max-w-56`} value={zoneFilter} onChange={(e) => setZoneFilter(e.target.value)}>
              <option value="">Todas las zonas</option>
              {zones.map((zone) => (
                <option key={zone} value={zone}>{zone}</option>
              ))}
            </select>
          )}
        </div>
        {visible.length === 0 ? (
          <EmptyState title="Aún no hay clientes conectados">
            Acepta una conexión en Oportunidades para poder escribirles.
          </EmptyState>
        ) : (
          <ul className="divide-y divide-line rounded-xl border border-line">
            {visible.map((item) => (
              <li key={item.matchId}>
                <label className="flex cursor-pointer items-start gap-3 px-3 py-3">
                  <input
                    type="checkbox"
                    className="mt-1"
                    checked={selected.has(item.matchId)}
                    onChange={() => toggle(item.matchId)}
                  />
                  <span className="flex-1">
                    <span className="block font-semibold text-ink">{item.tradeName}</span>
                    <span className="text-sm text-muted">
                      {item.contactName} · {item.city}
                      {item.coverageAreaName ? ` · ${item.coverageAreaName}` : ""}
                    </span>
                  </span>
                  {item.introductionSent && <Badge tone="ok">Ya enviado</Badge>}
                  <Link className="text-sm font-semibold text-primary hover:underline" to={`/app/opportunities/${item.matchId}`}>
                    Ficha
                  </Link>
                </label>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Card>
        <h2 className="mb-4 font-serif text-xl font-semibold text-ink">Catálogo de este envío</h2>
        <fieldset className="grid gap-2">
          <label className="flex items-start gap-2 text-sm text-ink">
            <input type="radio" name="catalog" checked={catalogSource === "PROFILE"} onChange={() => setCatalogSource("PROFILE")} />
            <span>
              Usar el PDF del escaparate
              {template.catalogAvailable
                ? ` (${template.catalogOriginalName || "catalogo.pdf"})`
                : " — ahora mismo no hay ninguno"}
            </span>
          </label>
          <label className="flex items-start gap-2 text-sm text-ink">
            <input type="radio" name="catalog" checked={catalogSource === "UPLOAD"} onChange={() => setCatalogSource("UPLOAD")} />
            <span>Subir un PDF solo para este envío (no sustituye el del perfil)</span>
          </label>
          <label className="flex items-start gap-2 text-sm text-ink">
            <input type="radio" name="catalog" checked={catalogSource === "NONE"} onChange={() => setCatalogSource("NONE")} />
            <span>Enviar sin catálogo</span>
          </label>
        </fieldset>
        {catalogSource === "UPLOAD" && (
          <div className="mt-3">
            <Field label="PDF de este envío">
              <input
                type="file"
                accept="application/pdf,.pdf"
                onChange={(event) => setFile(event.target.files?.[0] ?? null)}
              />
            </Field>
          </div>
        )}
        <div className="mt-6">
          <PrimaryButton className="w-full py-3 md:w-auto" disabled={busy} onClick={() => void send()}>
            <Icon name="send" className="text-lg" />
            Enviar correo
            {groupId ? " al grupo" : selected.size > 0 ? ` a ${selected.size}` : ""}
          </PrimaryButton>
        </div>
      </Card>
    </Page>
  );
}
