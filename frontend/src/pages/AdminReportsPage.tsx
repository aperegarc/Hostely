import { useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { Badge, Card, ErrorBanner, Page, PrimaryButton, SecondaryButton } from "../components/ui";

interface AdminReport {
  id: string;
  status: "OPEN" | "ACCEPTED" | "REJECTED";
  reason: "GHOST" | "CLOSED" | "UNREACHABLE" | "OTHER";
  details?: string | null;
  creditsToRefund: number;
  createdAt: string;
  resolvedAt?: string | null;
  matchId: string;
  hostelryId: string;
  hostelryName: string;
  hostelryCity: string;
  hosteleroEmail: string;
  distributorId: string;
  distributorName: string;
  distributorEmail: string;
  contact: {
    tradeName: string;
    contactName: string;
    phone: string;
    email: string;
    address?: string | null;
    city: string;
    province: string;
  };
  walletBalance?: number | null;
}

function reasonLabel(reason: AdminReport["reason"]) {
  if (reason === "GHOST") return "Negocio fantasma";
  if (reason === "CLOSED") return "Cerrado o no opera";
  if (reason === "UNREACHABLE") return "Contacto inútil";
  return "Otro motivo";
}

function statusLabel(status: AdminReport["status"]) {
  if (status === "OPEN") return "Pendiente";
  if (status === "ACCEPTED") return "Aceptado · crédito devuelto";
  return "Descartado";
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("es-ES", { dateStyle: "short", timeStyle: "short" });
}

export function AdminReportsPage() {
  const [reports, setReports] = useState<AdminReport[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  async function load() {
    setReports(await api<AdminReport[]>("/admin/reports"));
  }

  useEffect(() => {
    load().catch(() => setReports([]));
  }, []);

  async function decide(id: string, action: "accept" | "reject") {
    setError(null);
    setBusyId(id);
    try {
      await api(`/admin/reports/${id}/${action}`, { method: "POST" });
      await load();
    } catch (err) {
      setError(errorMessage(err, action === "accept" ? "No se pudo aceptar" : "No se pudo descartar"));
    } finally {
      setBusyId(null);
    }
  }

  const open = reports.filter((item) => item.status === "OPEN");
  const done = reports.filter((item) => item.status !== "OPEN");

  return (
    <Page
      title="Reportes"
      subtitle="Si confirmas que el negocio no es real, se devuelve el crédito y se suspende el local."
    >
      <ErrorBanner message={error} />
      {reports.length === 0 && <Card className="text-sm text-muted">No hay reportes.</Card>}
      {open.length > 0 && (
        <div className="grid gap-3">
          {open.map((report) => (
            <ReportCard
              key={report.id}
              report={report}
              busy={busyId === report.id}
              onAccept={() => void decide(report.id, "accept")}
              onReject={() => void decide(report.id, "reject")}
            />
          ))}
        </div>
      )}
      {done.length > 0 && (
        <div className="grid gap-3">
          {done.map((report) => (
            <ReportCard key={report.id} report={report} />
          ))}
        </div>
      )}
    </Page>
  );
}

function ReportCard({
  report,
  busy,
  onAccept,
  onReject,
}: {
  report: AdminReport;
  busy?: boolean;
  onAccept?: () => void;
  onReject?: () => void;
}) {
  const tone = report.status === "ACCEPTED" ? "ok" : report.status === "OPEN" ? "wait" : "danger";
  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <p className="font-serif text-lg font-semibold text-ink">{report.hostelryName}</p>
          <p className="text-sm text-muted">{report.hostelryCity} · {reasonLabel(report.reason)}</p>
        </div>
        <Badge tone={tone}>{statusLabel(report.status)}</Badge>
      </div>
      <div className="mt-3 grid gap-3 text-sm md:grid-cols-2">
        <div>
          <p className="font-medium text-muted">Contacto publicado</p>
          <p>{report.contact.contactName}</p>
          <p>{report.contact.phone}</p>
          <p>{report.contact.email}</p>
          {report.contact.address && <p>{report.contact.address}</p>}
          <p className="text-muted">{report.hosteleroEmail}</p>
        </div>
        <div>
          <p className="font-medium text-muted">Distribuidor</p>
          <p>{report.distributorName}</p>
          <p className="text-muted">{report.distributorEmail}</p>
          <p className="mt-2">A devolver: {report.creditsToRefund} crédito{report.creditsToRefund === 1 ? "" : "s"}</p>
        </div>
      </div>
      {report.details && <p className="mt-3 text-sm">{report.details}</p>}
      <p className="mt-2 text-xs text-muted">{formatDate(report.createdAt)}</p>
      {report.status === "OPEN" && onAccept && onReject && (
        <div className="mt-4 flex flex-wrap gap-2">
          <PrimaryButton disabled={busy} onClick={onAccept}>
            Aceptar y devolver crédito
          </PrimaryButton>
          <SecondaryButton disabled={busy} onClick={onReject}>
            Descartar
          </SecondaryButton>
        </div>
      )}
    </Card>
  );
}
