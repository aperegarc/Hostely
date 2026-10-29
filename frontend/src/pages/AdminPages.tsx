import { useEffect, useState, type FormEvent } from "react";
import { api, ApiError, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { Badge, Card, ErrorBanner, Field, Form, Page, PrimaryButton, SecondaryButton, inputClass } from "../components/ui";

interface AdminUser {
  id: string;
  email: string;
  role: "HOSTELER" | "DISTRIBUTOR" | "ADMIN";
  status: "PENDING" | "ACTIVE" | "SUSPENDED";
  createdAt: string;
  displayName: string;
  city?: string | null;
  profileId?: string | null;
}

interface AdminNeed {
  id: string;
  title: string;
  categoryName: string;
  status: string;
  hostelryId: string;
  hostelryName: string;
  city: string;
  hosteleroEmail: string;
}

interface AdminMatch {
  id: string;
  status: string;
  createdAt: string;
  hostelryId: string;
  hostelryName: string;
  hostelryCity: string;
  hosteleroEmail: string;
  distributorId: string;
  distributorName: string;
  distributorCity?: string | null;
  distributorEmail: string;
  needs: string[];
}

interface AdminDistributor {
  id: string;
  companyName: string;
  email: string;
  city?: string | null;
}

function roleLabel(role: AdminUser["role"]) {
  if (role === "HOSTELER") return "Hostelero";
  if (role === "DISTRIBUTOR") return "Distribuidor";
  return "Administrador";
}

function userStatusLabel(status: AdminUser["status"]) {
  if (status === "ACTIVE") return "Activo";
  if (status === "PENDING") return "Pendiente de correo";
  return "Suspendido";
}

function userStatusTone(status: AdminUser["status"]): "ok" | "wait" | "danger" {
  if (status === "ACTIVE") return "ok";
  if (status === "PENDING") return "wait";
  return "danger";
}

function needStatusLabel(status: string) {
  if (status === "ACTIVE") return "Activa";
  if (status === "DRAFT") return "Borrador";
  if (status === "CLOSED") return "Cerrada";
  if (status === "EXPIRED") return "Caducada";
  return status;
}

function matchStatusLabel(status: string) {
  if (status === "OPEN") return "Compatible";
  if (status === "INTERESTED") return "El hostelero está interesado";
  if (status === "UNLOCKED") return "Conexión aceptada";
  if (status === "CONTACTED") return "Ya hay contacto";
  if (status === "CLOSED") return "Cerrado";
  return status;
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("es-ES", { dateStyle: "short", timeStyle: "short" });
}

function CopyId({ label, value }: { label: string; value: string }) {
  const [copied, setCopied] = useState(false);
  return (
    <div className="flex flex-wrap items-center gap-2 text-xs text-muted">
      <span className="font-medium">{label}</span>
      <code className="max-w-full truncate rounded bg-surface-container px-1.5 py-0.5">{value}</code>
      <button
        type="button"
        className="underline"
        onClick={() => {
          void navigator.clipboard.writeText(value);
          setCopied(true);
          window.setTimeout(() => setCopied(false), 1500);
        }}
      >
        {copied ? "Copiado" : "Copiar"}
      </button>
    </div>
  );
}

export function AdminUsersPage() {
  const { user: me } = useAuth();
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [error, setError] = useState<string | null>(null);

  function load() {
    api<{ content: AdminUser[] }>("/admin/users")
      .then((page) => setUsers(page.content))
      .catch(() => setUsers([]));
  }

  useEffect(() => {
    load();
  }, []);

  async function setStatus(user: AdminUser, action: "suspend" | "activate") {
    setError(null);
    try {
      const updated = await api<AdminUser>(`/admin/users/${user.id}/${action}`, { method: "POST" });
      setUsers((current) => current.map((item) => (item.id === updated.id ? { ...item, ...updated } : item)));
    } catch (err) {
      setError(errorMessage(err, "No se pudo cambiar el estado"));
    }
  }

  return (
    <Page title="Usuarios">
      <ErrorBanner message={error} />
      {users.length === 0 && <Card className="text-sm text-muted">No hay usuarios.</Card>}
      <div className="grid gap-3">
        {users.map((user) => (
          <Card key={user.id}>
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div>
                <p className="text-lg font-semibold">{user.displayName}</p>
                <p className="text-sm text-muted">{user.email}</p>
              </div>
              <div className="flex flex-wrap gap-2">
                <Badge>{roleLabel(user.role)}</Badge>
                <Badge tone={userStatusTone(user.status)}>{userStatusLabel(user.status)}</Badge>
              </div>
            </div>
            <p className="mt-2 text-sm text-muted">
              {[user.city, formatDate(user.createdAt)].filter(Boolean).join(" · ")}
            </p>
            <div className="mt-3 grid gap-1">
              <CopyId label="ID de usuario" value={user.id} />
              {user.profileId && (
                <CopyId
                  label={user.role === "DISTRIBUTOR" ? "ID de perfil (créditos)" : "ID de negocio"}
                  value={user.profileId}
                />
              )}
            </div>
            {user.id !== me?.id && user.role !== "ADMIN" && (
              <div className="mt-4 flex flex-wrap gap-2">
                {user.status !== "SUSPENDED" && (
                  <SecondaryButton type="button" onClick={() => void setStatus(user, "suspend")}>
                    Suspender
                  </SecondaryButton>
                )}
                {user.status === "SUSPENDED" && (
                  <PrimaryButton type="button" onClick={() => void setStatus(user, "activate")}>
                    Activar
                  </PrimaryButton>
                )}
              </div>
            )}
          </Card>
        ))}
      </div>
    </Page>
  );
}

export function AdminNeedsPage() {
  const [needs, setNeeds] = useState<AdminNeed[]>([]);
  useEffect(() => {
    api<AdminNeed[]>("/admin/needs").then(setNeeds).catch(() => setNeeds([]));
  }, []);
  return (
    <Page title="Necesidades">
      {needs.length === 0 && <Card className="text-sm text-muted">No hay necesidades.</Card>}
      <div className="grid gap-3">
        {needs.map((need) => (
          <Card key={need.id}>
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div>
                <p className="text-lg font-semibold">{need.title}</p>
                <p className="text-sm text-muted">
                  {need.hostelryName} · {need.city}
                </p>
                <p className="text-sm text-muted">{need.hosteleroEmail}</p>
              </div>
              <Badge tone={need.status === "ACTIVE" ? "ok" : "neutral"}>{needStatusLabel(need.status)}</Badge>
            </div>
            <p className="mt-2 text-sm">Categoría: {need.categoryName}</p>
            <div className="mt-3 grid gap-1">
              <CopyId label="ID de necesidad" value={need.id} />
              <CopyId label="ID de negocio" value={need.hostelryId} />
            </div>
          </Card>
        ))}
      </div>
    </Page>
  );
}

export function AdminMatchesPage() {
  const [matches, setMatches] = useState<AdminMatch[]>([]);
  useEffect(() => {
    api<AdminMatch[]>("/admin/matches").then(setMatches).catch(() => setMatches([]));
  }, []);
  return (
    <Page title="Conexiones">
      {matches.length === 0 && <Card className="text-sm text-muted">No hay coincidencias.</Card>}
      <div className="grid gap-3">
        {matches.map((match) => (
          <Card key={match.id}>
            <div className="flex flex-wrap items-start justify-between gap-2">
              <p className="text-lg font-semibold">
                {match.hostelryName} → {match.distributorName}
              </p>
              <Badge
                tone={
                  match.status === "UNLOCKED" || match.status === "CONTACTED"
                    ? "ok"
                    : match.status === "INTERESTED"
                      ? "wait"
                      : "neutral"
                }
              >
                {matchStatusLabel(match.status)}
              </Badge>
            </div>
            <div className="mt-3 grid gap-3 text-sm md:grid-cols-2">
              <div>
                <p className="font-medium text-muted">Hostelero</p>
                <p>{match.hostelryName}</p>
                <p className="text-muted">{match.hostelryCity}</p>
                <p className="text-muted">{match.hosteleroEmail}</p>
              </div>
              <div>
                <p className="font-medium text-muted">Distribuidor</p>
                <p>{match.distributorName}</p>
                {match.distributorCity && <p className="text-muted">{match.distributorCity}</p>}
                <p className="text-muted">{match.distributorEmail}</p>
              </div>
            </div>
            {match.needs.length > 0 && (
              <div className="mt-3 flex flex-wrap gap-2">
                {match.needs.map((need, index) => (
                  <Badge key={`${need}-${index}`}>{need}</Badge>
                ))}
              </div>
            )}
            <p className="mt-2 text-xs text-muted">{formatDate(match.createdAt)}</p>
            <div className="mt-3 grid gap-1">
              <CopyId label="ID de conexión" value={match.id} />
              <CopyId label="ID de negocio" value={match.hostelryId} />
              <CopyId label="ID de perfil (créditos)" value={match.distributorId} />
            </div>
          </Card>
        ))}
      </div>
    </Page>
  );
}

export function AdminCreditsPage() {
  const [distributors, setDistributors] = useState<AdminDistributor[]>([]);
  const [distributorId, setDistributorId] = useState("");
  const [amount, setAmount] = useState("20");
  const [reason, setReason] = useState("Ajuste manual");
  const [error, setError] = useState<string | null>(null);
  const [ok, setOk] = useState<string | null>(null);

  useEffect(() => {
    api<AdminDistributor[]>("/admin/distributors")
      .then((items) => {
        setDistributors(items);
        setDistributorId((current) => current || items[0]?.id || "");
      })
      .catch(() => setDistributors([]));
  }, []);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setOk(null);
    try {
      const wallet = await api<{ balance: number }>("/admin/credits/grant", {
        method: "POST",
        body: JSON.stringify({
          distributorId,
          amount: Number(amount),
          reason: reason.trim() || "Admin grant",
        }),
      });
      const chosen = distributors.find((item) => item.id === distributorId);
      setOk(`Créditos otorgados a ${chosen?.companyName ?? "el distribuidor"}. Saldo actual: ${wallet.balance}`);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "No se pudo otorgar");
    }
  }

  return (
    <Page title="Otorgar créditos">
      <Card>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          {ok && <p className="rounded-md bg-ok-bg px-3 py-2 text-sm text-ok">{ok}</p>}
          <Field label="Distribuidor">
            <select
              className={inputClass}
              value={distributorId}
              onChange={(e) => setDistributorId(e.target.value)}
              required
            >
              {distributors.length === 0 && <option value="">No hay distribuidores</option>}
              {distributors.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.companyName} · {item.email}
                </option>
              ))}
            </select>
          </Field>
          {distributorId && <CopyId label="ID de perfil" value={distributorId} />}
          <Field label="Cantidad (máximo 500)">
            <input
              className={inputClass}
              type="number"
              min={1}
              max={500}
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              required
            />
          </Field>
          <Field label="Motivo (queda en auditoría)">
            <input
              className={inputClass}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              maxLength={200}
            />
          </Field>
          <PrimaryButton type="submit">Otorgar</PrimaryButton>
        </Form>
      </Card>
    </Page>
  );
}

interface FunnelResponse {
  registered: number;
  businesses: number;
  needs: number;
  coverage: number;
  matches: number;
  interests: number;
  unlocks: number;
  purchases: number;
  invites: number;
  reminders: number;
  dealsWon: number;
  dealsLost: number;
  interestLimitHits: number;
}

export function AdminFunnelPage() {
  const [funnel, setFunnel] = useState<FunnelResponse | null>(null);

  useEffect(() => {
    api<FunnelResponse>("/admin/funnel").then(setFunnel).catch(() => setFunnel(null));
  }, []);

  const rows: { label: string; value: number; hint: string }[] = funnel
    ? [
        { label: "Registros", value: funnel.registered, hint: "Cuentas creadas" },
        { label: "Negocios", value: funnel.businesses, hint: "Perfil hostelero o distribuidor" },
        { label: "Necesidades", value: funnel.needs, hint: "Publicadas por hosteleros" },
        { label: "Zonas", value: funnel.coverage, hint: "Cobertura de distribuidores" },
        { label: "Matches", value: funnel.matches, hint: "Coincidencias geo + categoría" },
        { label: "Intereses", value: funnel.interests, hint: "El hostelero pidió contacto" },
        { label: "Unlocks", value: funnel.unlocks, hint: "El KPI: ¿pagan el crédito?" },
        { label: "Compras Stripe", value: funnel.purchases, hint: "Packs pagados" },
        { label: "Invitaciones", value: funnel.invites, hint: "Hostelero invita proveedor" },
        { label: "Recordatorios", value: funnel.reminders, hint: "Interés sin unlock a 7 días" },
        { label: "Clientes ganados", value: funnel.dealsWon, hint: "El distribuidor cerró la venta (ROI)" },
        { label: "No salieron", value: funnel.dealsLost, hint: "Conexión aceptada sin venta" },
        {
          label: "Tasa de cierre",
          value: funnel.unlocks > 0 ? Math.round((funnel.dealsWon / funnel.unlocks) * 100) : 0,
          hint: "% de unlocks que acaban en cliente",
        },
        { label: "Tope de proveedores", value: funnel.interestLimitHits, hint: "Hosteleros que llegaron al máximo" },
      ]
    : [];

  return (
    <Page title="Embudo" subtitle="Conteos de analytics_events. El número que importa es Unlocks.">
      {!funnel ? (
        <p className="text-sm text-muted">No se pudo cargar el embudo.</p>
      ) : (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          {rows.map((row) => (
            <Card key={row.label}>
              <p className="text-sm font-semibold text-muted">{row.label}</p>
              <p className="mt-1 font-serif text-3xl font-semibold text-primary">{row.value}</p>
              <p className="mt-1 text-xs text-muted">{row.hint}</p>
            </Card>
          ))}
        </div>
      )}
    </Page>
  );
}
