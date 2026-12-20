import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import type { PublicOpportunity, WalletResponse } from "../api/types";
import { Icon } from "../components/Icon";
import { LowBalanceNotice } from "../components/LowBalanceNotice";
import { NeedQualifiers } from "../components/NeedQualifiers";
import { MailDeliveryNote } from "../components/MailDeliveryNote";
import { RatingView } from "../components/RatingStars";
import {
  Badge,
  Card,
  EmptyState,
  ErrorBanner,
  Page,
  PrimaryButton,
  SectionTitle,
  Skeleton,
} from "../components/ui";
import { establishmentIcon } from "../lib/labels";

export function OpportunitiesPage() {
  const [items, setItems] = useState<PublicOpportunity[] | null>(null);
  const [wallet, setWallet] = useState<WalletResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [sendingId, setSendingId] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([
      api<PublicOpportunity[]>("/distributor/opportunities"),
      api<WalletResponse>("/credits"),
    ])
      .then(([nextItems, nextWallet]) => {
        setItems(nextItems);
        setWallet(nextWallet);
      })
      .catch(() => {
        setItems([]);
        setWallet(null);
      });
  }, []);

  async function sendIntroduction(id: string) {
    setError(null);
    setSendingId(id);
    try {
      const updated = await api<PublicOpportunity>(`/distributor/opportunities/${id}/introduce`, { method: "POST" });
      setItems((current) => (current ?? []).map((item) => (item.id === id ? updated : item)));
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar el correo"));
    } finally {
      setSendingId(null);
    }
  }

  if (!items) {
    return (
      <div className="grid gap-4">
        <Skeleton className="h-24" />
        <Skeleton className="h-48" />
      </div>
    );
  }

  const requests = items.filter((item) => item.hosteleroInterested && !item.unlocked);
  const compatible = items.filter((item) => !item.hosteleroInterested && !item.unlocked);
  const accepted = items.filter((item) => item.unlocked);
  const cost = wallet?.unlockCost ?? 1;

  return (
    <Page
      title="Gestión de oportunidades"
      subtitle="Administra tus conexiones y descubre clientes de tu zona."
      action={
        <div className="flex flex-wrap items-center gap-3">
          <Link
            to="/app/mail"
            className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-white shadow-soft hover:opacity-90"
          >
            <Icon name="mail" className="text-lg" />
            Correo a varios
          </Link>
          <div className="flex min-w-48 items-center gap-4 rounded-md border border-line bg-surface p-4 shadow-soft">
          <div className="flex h-10 w-10 items-center justify-center rounded-full bg-surface-container text-primary">
            <Icon name="toll" />
          </div>
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-muted">Saldo disponible</p>
            <p className="font-serif text-xl font-semibold text-ink">
              {wallet?.balance ?? "—"} <span className="text-sm font-normal text-muted">créditos</span>
            </p>
          </div>
        </div>
        </div>
      }
    >
      <ErrorBanner message={error} />
      {wallet && requests.length > 0 && (
        <LowBalanceNotice
          balance={wallet.balance}
          unlockCost={wallet.unlockCost}
          freeUnlocks={wallet.featuredUnlocksFree}
        />
      )}
      {items.length === 0 && (
        <EmptyState title="No hay oportunidades compatibles ahora mismo">
          Define el escaparate y una zona de reparto para ver hosteleros de tu área.
        </EmptyState>
      )}

      {requests.length > 0 && (
        <section>
          <SectionTitle
            icon={<Icon name="waving_hand" className="text-wait" />}
            badge={<Badge tone="wait">{requests.length} nuevas</Badge>}
          >
            Solicitudes de contacto
          </SectionTitle>
          <Card className="overflow-hidden p-0 md:p-0">
            {requests.map((item, index) => (
              <div
                key={item.id}
                className={`flex flex-col items-start justify-between gap-4 p-6 md:flex-row md:items-center ${
                  index < requests.length - 1 ? "border-b border-line" : ""
                }`}
              >
                <div className="flex items-start gap-4">
                  <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-md border border-line bg-surface-container text-muted">
                    <Icon name={establishmentIcon(item.establishmentType.code)} />
                  </div>
                  <div>
                    <div className="mb-1 flex flex-wrap items-center gap-2">
                      <h3 className="text-sm font-semibold text-ink">
                        {item.establishmentType.name} · {item.city}
                      </h3>
                      <Badge tone="wait">
                        <Icon name="lock" className="mr-1 text-sm" />
                        Privado
                      </Badge>
                    </div>
                    <p className="text-sm text-muted">
                      {item.needs.map((need) => need.category.name).join(" · ") || "Compatible"}
                      {" · "}
                      {item.city}
                    </p>
                    {item.needs.map((need) => <NeedQualifiers key={need.id} need={need} detail />)}
                    {item.otherProviders != null && (
                      <p className="mt-1 text-xs text-muted">
                        {item.otherProviders === 0
                          ? "Solo te lo ha pedido a ti"
                          : `${item.otherProviders} proveedor${item.otherProviders === 1 ? "" : "es"} más en contacto`}
                      </p>
                    )}
                    <div className="mt-1">
                      <RatingView rating={item.rating} />
                    </div>
                  </div>
                </div>
                <Link to={`/app/opportunities/${item.id}`} className="w-full md:w-auto">
                  <PrimaryButton className="w-full md:w-auto">
                    Aceptar conexión
                    <span className="rounded bg-black/20 px-2 py-0.5 text-xs text-white">
                      {cost === 0 ? "vitrina" : `-${cost} créditos`}
                    </span>
                  </PrimaryButton>
                </Link>
              </div>
            ))}
          </Card>
        </section>
      )}

      {accepted.length > 0 && (
        <section>
          <SectionTitle
            icon={<Icon name="handshake" className="text-ok" />}
            badge={<Badge tone="ok">{accepted.length} activos</Badge>}
          >
            Tus clientes conectados
          </SectionTitle>
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {accepted.map((item) => (
              <Card key={item.id}>
                <div className="mb-4 flex items-start justify-between">
                  <div className="flex h-12 w-12 items-center justify-center rounded-md border border-line bg-surface-container text-primary">
                    <Icon name="storefront" />
                  </div>
                  <Badge tone="ok">
                    <Icon name="check_circle" className="mr-1 text-sm" />
                    {item.outcome === "WON"
                      ? "Cliente ganado"
                      : item.outcome === "LOST"
                        ? "No salió"
                        : item.introductionSent
                          ? "Ficha enviada"
                          : "Conectado"}
                  </Badge>
                </div>
                <h3 className="text-sm font-semibold text-ink">
                  {item.tradeName || item.contact?.tradeName || `${item.establishmentType.name} · ${item.city}`}
                </h3>
                <p className="mb-4 text-sm text-muted">
                  {item.city}
                  {item.province ? `, ${item.province}` : ""}
                </p>
                {item.contact && (
                  <p className="mb-3 text-sm">
                    <a className="text-primary hover:underline" href={`tel:${item.contact.phone}`}>{item.contact.phone}</a>
                    {" · "}
                    <a className="text-primary hover:underline" href={`mailto:${item.contact.email}`}>{item.contact.email}</a>
                  </p>
                )}
                <MailDeliveryNote item={item} />
                <div className="mt-3 flex flex-col gap-2">
                <PrimaryButton
                  className="w-full"
                  disabled={sendingId === item.id}
                  onClick={() => void sendIntroduction(item.id)}
                >
                  <Icon name="send" className="text-lg" />
                  {item.introductionSent ? "Reenviar con plantilla" : "Enviar con plantilla"}
                </PrimaryButton>
                <Link className="block text-center text-sm font-semibold text-primary hover:underline" to={`/app/mail?matchId=${item.id}`}>
                  Personalizar texto o catálogo
                </Link>
                <Link className="block text-center text-sm font-semibold text-primary hover:underline" to={`/app/opportunities/${item.id}`}>
                  Ver detalle
                </Link>
                </div>
              </Card>
            ))}
          </div>
        </section>
      )}

      {compatible.length > 0 && (
        <section>
          <SectionTitle icon={<Icon name="radar" className="text-muted" />}>Explorar mercado</SectionTitle>
          <div className="mb-6 flex items-start gap-4 rounded-xl border border-line bg-surface-low p-6 shadow-soft">
            <Icon name="info" className="mt-1 text-primary" />
            <div>
              <h3 className="text-sm font-semibold text-ink">Hosteleros en tu zona</h3>
              <p className="mt-1 text-sm text-muted">
                Coinciden con tu área y categorías, pero aún no han pedido contacto. Sus datos permanecen ocultos.
                No se pueden gastar créditos aquí.
              </p>
            </div>
          </div>
          <Card className="overflow-hidden p-0 opacity-90 md:p-0">
            {compatible.map((item, index) => (
              <Link
                key={item.id}
                to={`/app/opportunities/${item.id}`}
                className={`flex items-center justify-between p-4 hover:bg-surface-low ${
                  index < compatible.length - 1 ? "border-b border-line" : ""
                }`}
              >
                <div className="flex items-center gap-4">
                  <div className="flex h-10 w-10 items-center justify-center rounded-full border border-line bg-surface-container text-muted">
                    <Icon name="lock" className="text-xl" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-ink">{item.establishmentType.name} (oculto)</p>
                    <p className="text-sm text-muted">
                      {item.city}
                      {item.province ? ` · ${item.province}` : ""} · {item.needs.map((need) => need.category.name).join(" · ")}
                    </p>
                  </div>
                </div>
              </Link>
            ))}
          </Card>
        </section>
      )}
    </Page>
  );
}
