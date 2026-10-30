import { useEffect, useState } from "react";
import { distributorName } from "../lib/labels";
import { Link, useParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import type { HostelryMatch } from "../api/types";
import { DistributorShopWindow } from "../components/DistributorShopWindow";
import { Icon } from "../components/Icon";
import { RatingMini, RatingPicker } from "../components/RatingStars";
import { Badge, Card, CategoryChip, ErrorBanner, PrimaryButton, Skeleton } from "../components/ui";

export function HostelryMatchDetailPage() {
  const { id } = useParams();
  const [match, setMatch] = useState<HostelryMatch | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function load() {
    if (!id) return;
    setMatch(await api<HostelryMatch>(`/hostelries/me/matches/${id}`));
  }

  useEffect(() => {
    load().catch((err) => setError(errorMessage(err, "No se encontró este proveedor")));
  }, [id]);

  async function showInterest() {
    if (!id) return;
    setBusy(true);
    setError(null);
    try {
      setMatch(await api<HostelryMatch>(`/hostelries/me/matches/${id}/interest`, { method: "POST" }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar el interés"));
    } finally {
      setBusy(false);
    }
  }

  async function rate(score: number) {
    if (!id) return;
    setBusy(true);
    setError(null);
    try {
      setMatch(await api<HostelryMatch>(`/hostelries/me/matches/${id}/rating`, {
        method: "POST",
        body: JSON.stringify({ score }),
      }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo guardar la valoración"));
    } finally {
      setBusy(false);
    }
  }

  if (!match) {
    return (
      <div className="space-y-4">
        <ErrorBanner message={error} />
        {!error && <Skeleton className="h-40" />}
      </div>
    );
  }

  const distributor = match.distributor;

  return (
    <div>
      <Link to="/app/matches" className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-muted hover:text-ink">
        <Icon name="arrow_back" className="text-lg" />
        Volver a Proveedores
      </Link>
      <ErrorBanner message={error} />
      <div className="grid grid-cols-1 gap-8 md:grid-cols-12">
        <div className="space-y-6 md:col-span-8">
          <Card className="md:p-8">
            <div className="mb-6 flex items-start gap-4">
              <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-lg border border-line bg-surface-container text-primary">
                <Icon name="storefront" className="text-3xl" />
              </div>
              <div>
                <h1 className="font-serif text-2xl font-bold tracking-tight text-ink md:text-[28px] md:leading-9">
                  {distributorName(distributor)}
                </h1>
                <div className="mt-2 flex flex-wrap items-center gap-2 text-sm text-muted">
                  <RatingMini rating={distributor.rating} />
                  {distributor.city && (
                    <>
                      <span className="text-line">·</span>
                      <span className="inline-flex items-center gap-1">
                        <Icon name="location_on" className="text-base" />
                        {distributor.city}{distributor.province ? `, ${distributor.province}` : ""}
                      </span>
                    </>
                  )}
                </div>
              </div>
            </div>
            {distributor.commercialDescription && (
              <p className="mb-6 text-muted">{distributor.commercialDescription}</p>
            )}
            <h3 className="mb-4 border-b border-line pb-2 font-serif text-xl font-semibold text-ink">
              Puede cubrir
            </h3>
            <div className="flex flex-wrap gap-2">
              {match.needs.length === 0 ? (
                <p className="text-sm text-muted">Tus necesidades activas.</p>
              ) : (
                match.needs.map((need) => (
                  <CategoryChip key={need.id}>{need.title || need.category.name}</CategoryChip>
                ))
              )}
            </div>
          </Card>
          <DistributorShopWindow distributor={distributor} />
        </div>

        <div className="space-y-6 md:col-span-4">
          {!match.interested && (
            <Card className="text-center">
              <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-surface-container">
                <Icon name="handshake" className="text-3xl text-primary" />
              </div>
              <h3 className="mb-2 font-serif text-xl font-semibold text-ink">¿Te encaja?</h3>
              <p className="mb-6 text-sm text-muted">
                Avísale. Hasta que acepte la conexión no ves su teléfono ni él el tuyo: el contacto es solo dentro de Hostely.
              </p>
              <PrimaryButton className="w-full py-3" disabled={busy} onClick={showInterest}>
                Me interesa
              </PrimaryButton>
            </Card>
          )}
          {match.interested && !match.connectionAccepted && (
            <Card>
              <Badge tone="wait">Interés enviado</Badge>
              <p className="mt-3 text-sm text-wait">
                Ya mostraste interés. Cuando el distribuidor acepte la conexión, veréis el contacto de ambos.
              </p>
            </Card>
          )}
          {match.connectionAccepted && (
            <>
              <Card>
                <div className="mb-6 flex items-center justify-between border-b border-line pb-4">
                  <h3 className="font-serif text-xl font-semibold text-ink">Contacto</h3>
                  <Badge tone="ok">
                    <Icon name="check_circle" className="mr-1 text-sm" />
                    Conectado
                  </Badge>
                </div>
                <div className="space-y-3 text-sm">
                  {distributor.phone && (
                    <a className="flex items-center gap-2 text-ink hover:text-primary" href={`tel:${distributor.phone}`}>
                      <Icon name="call" />
                      {distributor.phone}
                    </a>
                  )}
                  {distributor.email && (
                    <a className="flex items-center gap-2 break-all text-ink hover:text-primary" href={`mailto:${distributor.email}`}>
                      <Icon name="mail" />
                      {distributor.email}
                    </a>
                  )}
                </div>
              </Card>
              <Card>
                <p className="text-sm font-semibold text-ink">Valorar este distribuidor</p>
                <p className="mt-1 text-sm text-muted">Solo una nota de 1 a 5. No se publican opiniones ni nombres.</p>
                <div className="mt-2">
                  <RatingPicker value={match.myScore} disabled={busy} onChange={rate} />
                </div>
              </Card>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
