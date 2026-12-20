import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { HostelryMatch, HostelryPromotion, NeedResponse, PublicOpportunity, WalletResponse } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { AuthImage } from "../components/AuthImage";
import { Icon } from "../components/Icon";
import { LowBalanceNotice } from "../components/LowBalanceNotice";
import { RatingView } from "../components/RatingStars";
import { Badge, Card, EmptyState, Page, PrimaryButton, Skeleton, TextLink } from "../components/ui";
import { needStatusLabel, todayLabel, distributorName } from "../lib/labels";

export function DashboardPage() {
  const { user } = useAuth();
  if (user?.role === "HOSTELER") return <HostelerDashboard />;
  if (user?.role === "DISTRIBUTOR") return <DistributorDashboard />;
  return (
    <Page title="Administración" subtitle="Usuarios, reportes, necesidades, conexiones y créditos.">
      <div className="grid gap-4 md:grid-cols-2">
        <Card>
          <TextLink to="/app/admin/users">Ver usuarios</TextLink>
        </Card>
        <Card>
          <TextLink to="/app/admin/reports">Reportes de negocios</TextLink>
        </Card>
        <Card>
          <TextLink to="/app/admin/credits">Otorgar créditos</TextLink>
        </Card>
        <Card>
          <TextLink to="/app/admin/funnel">Embudo de lanzamiento</TextLink>
        </Card>
      </div>
    </Page>
  );
}

function HostelerDashboard() {
  const [needs, setNeeds] = useState<NeedResponse[] | null>(null);
  const [matches, setMatches] = useState<HostelryMatch[] | null>(null);
  const [promos, setPromos] = useState<HostelryPromotion[]>([]);

  useEffect(() => {
    Promise.all([
      api<NeedResponse[]>("/needs/me"),
      api<HostelryMatch[]>("/hostelries/me/matches"),
      api<HostelryPromotion[]>("/hostelries/me/promotions").catch(() => [] as HostelryPromotion[]),
    ])
      .then(([nextNeeds, nextMatches, nextPromos]) => {
        setNeeds(nextNeeds);
        setMatches(nextMatches);
        setPromos(nextPromos);
      })
      .catch(() => {
        setNeeds([]);
        setMatches([]);
      });
  }, []);

  if (!needs || !matches) {
    return (
      <div className="grid gap-4">
        <Skeleton className="h-36" />
        <Skeleton className="h-48" />
      </div>
    );
  }

  const active = needs.filter((n) => n.status === "ACTIVE");
  const waiting = matches.filter((m) => m.interested && !m.connectionAccepted);
  const accepted = matches.filter((m) => m.connectionAccepted);
  const suggested = matches.filter((m) => !m.interested && !m.connectionAccepted);
  const dateLabel = todayLabel();

  return (
    <div>
      <section className="mb-8">
        <h1 className="font-serif text-xl font-semibold text-ink">Resumen de Actividad</h1>
        <p className="mt-1 text-sm capitalize text-muted">{dateLabel}</p>
      </section>
      <div className="mb-8 grid grid-cols-2 gap-4">
        <Card className="flex flex-col justify-between">
          <div>
            <div className="mb-2 flex items-center justify-between">
              <Icon name="list_alt" className="text-primary" />
              <span className="text-sm font-semibold text-muted">Necesidades</span>
            </div>
            <p className="font-serif text-3xl font-bold text-primary">{active.length}</p>
            <p className="text-sm text-muted">Activas</p>
          </div>
          <Link to="/app/needs" className="mt-4">
            <PrimaryButton className="w-full">Publicar</PrimaryButton>
          </Link>
        </Card>
        <div className="grid grid-rows-2 gap-4">
          <Link to="/app/matches" className="block">
            <Card className="flex h-full items-center justify-between">
              <div>
                <p className="mb-1 text-sm font-semibold text-muted">Proveedores</p>
                <p className="font-serif text-xl font-semibold text-primary">{accepted.length}</p>
              </div>
              <span className="rounded-full bg-ok-bg p-2 text-ok">
                <Icon name="local_shipping" />
              </span>
            </Card>
          </Link>
          <Link to="/app/matches" className="block">
            <Card className="flex h-full items-center justify-between">
              <div>
                <p className="mb-1 text-sm font-semibold text-muted">Solicitudes</p>
                <p className="font-serif text-xl font-semibold text-wait">{waiting.length}</p>
              </div>
              <span className="rounded-full bg-wait-bg p-2 text-wait">
                <Icon name="pending_actions" />
              </span>
            </Card>
          </Link>
        </div>
      </div>
      {promos.length > 0 && (
        <section className="mb-8">
          <h2 className="mb-4 font-serif text-xl font-semibold text-ink">En tu zona</h2>
          <p className="mb-4 text-sm text-muted">
            Ofertas destacadas de tu zona: puedes ver qué proponen. El teléfono y el email solo aparecen si conectáis en Hostely.
          </p>
          <div className="-mx-5 flex gap-4 overflow-x-auto px-5 pb-2 md:mx-0 md:px-0">
            {promos.map((promo) => (
              <Card key={promo.id} className="min-w-[260px] flex-shrink-0">
                {promo.hasImage && (
                  <AuthImage
                    path={`/hostelries/me/promotions/${promo.id}/image`}
                    alt=""
                    className="mb-3 h-32 w-full rounded-lg object-cover"
                  />
                )}
                <p className="text-xs font-semibold uppercase tracking-wider text-primary">Destacado</p>
                <h3 className="mt-1 font-serif text-lg font-semibold text-ink">{promo.headline}</h3>
                <p className="text-sm text-muted">{promo.companyName}</p>
                {promo.body && <p className="mt-2 line-clamp-3 text-sm text-ink">{promo.body}</p>}
                {promo.canRequestInterest && promo.matchId ? (
                  <Link to={`/app/matches/${promo.matchId}`} className="mt-3 block">
                    <PrimaryButton className="w-full">Ver y solicitar</PrimaryButton>
                  </Link>
                ) : promo.matchId ? (
                  <Link to={`/app/matches/${promo.matchId}`} className="mt-3 block text-sm font-semibold text-primary hover:underline">
                    Ver escaparate
                  </Link>
                ) : (
                  <p className="mt-3 text-sm text-muted">Publica una necesidad de su categoría para poder solicitarle contacto.</p>
                )}
              </Card>
            ))}
          </div>
        </section>
      )}
      <section className="mb-8">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-serif text-xl font-semibold text-ink">Necesidades recientes</h2>
          <TextLink to="/app/needs">Ver todas</TextLink>
        </div>
        {needs.length === 0 ? (
          <EmptyState title="Aún no has publicado nada" action={<TextLink to="/app/needs">Publicar una necesidad</TextLink>}>
            Di qué te falta (bebidas, congelados, limpieza…) y te mostramos quién reparte eso en tu zona.
          </EmptyState>
        ) : (
          <Card className="overflow-hidden p-0 md:p-0">
            {needs.slice(0, 5).map((need, index) => (
              <div
                key={need.id}
                className={`flex items-center justify-between p-4 ${index < Math.min(needs.length, 5) - 1 ? "border-b border-line" : ""}`}
              >
                <div>
                  <p className="text-sm font-semibold text-ink">{need.title || need.category.name}</p>
                  <p className="text-sm text-muted">{need.category.name}</p>
                </div>
                <Badge tone={need.status === "ACTIVE" ? "ok" : "neutral"}>{needStatusLabel(need.status)}</Badge>
              </div>
            ))}
          </Card>
        )}
      </section>
      <section>
        <h2 className="mb-4 font-serif text-xl font-semibold text-ink">Sugerencias para ti</h2>
        {suggested.length === 0 ? (
          <EmptyState
            title={active.length > 0 ? "Hay necesidad, pero nadie cubre tu punto" : "Todavía no hay coincidencias"}
            action={<TextLink to="/app/matches">Invitar a un proveedor</TextLink>}
          >
            {active.length > 0
              ? "El matching está bien: en el lanzamiento de Vigo–Pontevedra aún hay pocos distribuidores. Invita al que ya te sirve."
              : "Publica una necesidad activa para ver distribuidores de tu zona."}
          </EmptyState>
        ) : (
          <div className="-mx-5 flex gap-4 overflow-x-auto px-5 pb-2 md:mx-0 md:px-0">
            {suggested.map((match) => (
              <Card key={match.id} className="min-w-[240px] flex-shrink-0">
                <div className="mb-3 flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-full border border-line bg-surface-container">
                    <Icon name="storefront" className="text-primary" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-ink">{distributorName(match.distributor)}</p>
                    <p className="text-xs text-muted">
                      {match.needs.map((need) => need.category.name).join(" · ") || "Compatible"}
                    </p>
                  </div>
                </div>
                <RatingView rating={match.distributor.rating} />
                {match.distributor.commercialDescription && (
                  <p className="mt-2 line-clamp-2 text-sm text-muted">{match.distributor.commercialDescription}</p>
                )}
                <Link to={`/app/matches/${match.id}`} className="mt-3 block">
                  <span className="flex w-full justify-center rounded-md border border-line py-1.5 text-sm font-semibold hover:bg-surface-container">
                    Ver perfil
                  </span>
                </Link>
              </Card>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

function DistributorDashboard() {
  const [opps, setOpps] = useState<PublicOpportunity[] | null>(null);
  const [wallet, setWallet] = useState<WalletResponse | null>(null);

  useEffect(() => {
    Promise.all([
      api<PublicOpportunity[]>("/distributor/opportunities"),
      api<WalletResponse>("/credits"),
    ])
      .then(([nextOpps, nextWallet]) => {
        setOpps(nextOpps);
        setWallet(nextWallet);
      })
      .catch(() => {
        setOpps([]);
        setWallet(null);
      });
  }, []);

  if (!opps) {
    return (
      <div className="grid gap-4 md:grid-cols-2">
        <Skeleton className="h-28" />
        <Skeleton className="h-28" />
      </div>
    );
  }

  const requests = opps.filter((o) => o.hosteleroInterested && !o.unlocked);
  const compatible = opps.filter((o) => !o.hosteleroInterested && !o.unlocked);
  const accepted = opps.filter((o) => o.unlocked);

  return (
    <Page title="Resumen" subtitle="Primero las solicitudes: ahí sí tiene sentido gastar créditos.">
      {wallet && (
        <LowBalanceNotice
          balance={wallet.balance}
          unlockCost={wallet.unlockCost}
          freeUnlocks={wallet.featuredUnlocksFree}
        />
      )}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <Card>
          <p className="text-sm font-semibold text-muted">Solicitudes de contacto</p>
          <p className="mt-1 font-serif text-3xl font-bold text-wait">{requests.length}</p>
          <p className="mt-2 text-sm text-muted">Hosteleros que ya mostraron interés.</p>
          <div className="mt-3">
            <TextLink to="/app/opportunities">Revisar solicitudes</TextLink>
          </div>
        </Card>
        <Card>
          <p className="text-sm font-semibold text-muted">Tus clientes</p>
          <p className="mt-1 font-serif text-3xl font-bold text-primary">{accepted.length}</p>
          <p className="mt-2 text-sm text-muted">Conexiones aceptadas. Puedes escribirles y adjuntar un catálogo.</p>
          <div className="mt-3">
            <TextLink to="/app/mail">Enviar correos</TextLink>
          </div>
        </Card>
        <Card>
          <p className="text-sm font-semibold text-muted">Compatibles sin interés</p>
          <p className="mt-1 font-serif text-3xl font-bold text-ink">{compatible.length}</p>
          <p className="mt-2 text-sm text-muted">No gastes créditos aquí: aún no te han pedido contacto.</p>
        </Card>
        <Card>
          <p className="text-sm font-semibold text-muted">Créditos disponibles</p>
          <p className="mt-1 font-serif text-3xl font-bold text-primary">{wallet?.balance ?? "—"}</p>
          <p className="mt-2 text-sm text-muted">
            {wallet?.featuredUnlocksFree
              ? "Tienes vitrina activa: aceptar solicitudes no gasta créditos extra."
              : `Aceptar una conexión cuesta ${wallet?.unlockCost ?? 1}.`}
          </p>
          <div className="mt-3">
            <TextLink to="/app/ads">Destacar en vitrina</TextLink>
          </div>
        </Card>
      </div>
    </Page>
  );
}
