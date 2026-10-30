import { useEffect, useMemo, useState } from "react";
import { distributorName } from "../lib/labels";
import { DeliveryTerms } from "../components/DeliveryTerms";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { HostelryMatch } from "../api/types";
import { Icon } from "../components/Icon";
import { RatingMini } from "../components/RatingStars";
import { InviteDistributorCard } from "../components/InviteDistributorCard";
import { Badge, CategoryChip, EmptyState, Page, Skeleton } from "../components/ui";

const MAX_PER_NEED = 3;

export function HostelryMatchesPage() {
  const [matches, setMatches] = useState<HostelryMatch[] | null>(null);
  const [categoryFilter, setCategoryFilter] = useState<string>("all");

  useEffect(() => {
    api<HostelryMatch[]>("/hostelries/me/matches").then(setMatches).catch(() => setMatches([]));
  }, []);

  const accepted = matches?.filter((match) => match.connectionAccepted) ?? [];
  const waiting = matches?.filter((match) => match.interested && !match.connectionAccepted) ?? [];
  const compatible = matches?.filter((match) => !match.interested && !match.connectionAccepted) ?? [];

  const categoryOptions = useMemo(() => {
    const names = new Set<string>();
    for (const match of compatible) {
      for (const need of match.needs) names.add(need.category.name);
      for (const category of match.distributor.categories) names.add(category.name);
    }
    return [...names].sort((a, b) => a.localeCompare(b, "es"));
  }, [compatible]);

  const filteredCompatible = compatible.filter((match) => {
    if (categoryFilter === "all") return true;
    return (
      match.needs.some((need) => need.category.name === categoryFilter)
      || match.distributor.categories.some((category) => category.name === categoryFilter)
    );
  });

  // Igual que el tope del servidor: cada necesidad se comparte con pocos proveedores.
  const perNeed = new Map<string, { name: string; count: number }>();
  for (const match of [...accepted, ...waiting]) {
    for (const need of match.needs) {
      const entry = perNeed.get(need.id) ?? { name: need.title || need.category.name, count: 0 };
      entry.count += 1;
      perNeed.set(need.id, entry);
    }
  }
  const fullNeeds = [...perNeed.values()].filter((entry) => entry.count >= MAX_PER_NEED).map((entry) => entry.name);

  if (!matches) {
    return <Skeleton className="h-40" />;
  }

  return (
    <Page
      title="Proveedores"
      subtitle="Gestiona tus conexiones con distribuidores y descubre quién cubre tus necesidades."
    >
      {matches.length === 0 && (
        <div className="flex flex-col gap-6">
          <EmptyState title="Nadie cubre tu punto todavía">
            Si ya publicaste una necesidad activa y aquí no hay nadie, no es un fallo: en este lanzamiento hay pocos distribuidores en Vigo–Pontevedra. Invita al que ya te sirve.
          </EmptyState>
          <InviteDistributorCard />
        </div>
      )}
      {matches.length > 0 && (
        <div className="grid grid-cols-1 gap-8 lg:grid-cols-12">
          <div className="flex flex-col gap-8 lg:col-span-8">
            <section>
              <div className="mb-4 flex items-center justify-between">
                <h2 className="flex items-center gap-2 font-serif text-xl font-semibold text-ink">
                  <Icon name="handshake" filled className="text-ok" />
                  Tus proveedores
                </h2>
                {accepted.length > 0 && (
                  <Badge tone="ok">{accepted.length} {accepted.length === 1 ? "activo" : "activos"}</Badge>
                )}
              </div>
              {accepted.length === 0 ? (
                <p className="rounded-xl border border-line bg-surface px-4 py-6 text-sm text-muted">
                  Cuando un distribuidor acepte tu interés, verás aquí su teléfono y email.
                </p>
              ) : (
                <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                  {accepted.map((match) => (
                    <AcceptedCard key={match.id} match={match} />
                  ))}
                </div>
              )}
            </section>

            <section>
              <div className="mb-4 flex items-center justify-between">
                <h2 className="flex items-center gap-2 font-serif text-xl font-semibold text-ink">
                  <Icon name="schedule" className="text-wait" />
                  Esperando respuesta
                </h2>
                {waiting.length > 0 && (
                  <Badge tone="wait">{waiting.length} {waiting.length === 1 ? "pendiente" : "pendientes"}</Badge>
                )}
              </div>
              {waiting.length === 0 ? (
                <p className="text-sm text-muted">No hay solicitudes pendientes.</p>
              ) : (
                <div className="overflow-hidden rounded-xl border border-line bg-surface shadow-soft">
                  {waiting.map((match, index) => (
                    <Link
                      key={match.id}
                      to={`/app/matches/${match.id}`}
                      className={`flex flex-col justify-between gap-4 bg-wait-bg/10 p-4 md:flex-row md:items-center md:px-6 ${
                        index < waiting.length - 1 ? "border-b border-line" : ""
                      }`}
                    >
                      <div className="flex items-center gap-4">
                        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-line bg-surface-container text-muted">
                          <Icon name="local_shipping" className="text-xl" />
                        </div>
                        <div>
                          <h3 className="text-sm font-semibold text-ink">{distributorName(match.distributor)}</h3>
                          <p className="text-sm text-muted">
                            {match.needs.map((need) => need.category.name).join(" · ") || "Compatible"}
                          </p>
                        </div>
                      </div>
                      <Badge tone="wait">Interés enviado</Badge>
                    </Link>
                  ))}
                </div>
              )}
            </section>
          </div>

          <aside className="lg:col-span-4">
            <section className="lg:sticky lg:top-24">
              <h2 className="mb-4 flex items-center gap-2 font-serif text-xl font-semibold text-ink">
                <Icon name="hub" className="text-primary" />
                Compatibles
              </h2>
              <div className="rounded-xl border border-line bg-surface p-1 shadow-soft">
                <div className="border-b border-line p-4">
                  <p className="mb-1 text-sm text-muted">Sugerencias según tus necesidades activas.</p>
                  <p className="mb-3 text-xs text-muted">
                    Puedes pedir contacto a {MAX_PER_NEED} proveedores por necesidad
                    {fullNeeds.length > 0 ? ` · ya completa: ${fullNeeds.join(", ")}` : ""}.
                  </p>
                  <div className="flex gap-2 overflow-x-auto pb-1">
                    <FilterChip
                      active={categoryFilter === "all"}
                      onClick={() => setCategoryFilter("all")}
                    >
                      Todos
                    </FilterChip>
                    {categoryOptions.map((name) => (
                      <FilterChip
                        key={name}
                        active={categoryFilter === name}
                        onClick={() => setCategoryFilter(name)}
                      >
                        {name}
                      </FilterChip>
                    ))}
                  </div>
                </div>
                {filteredCompatible.length === 0 ? (
                  <p className="p-4 text-sm text-muted">No hay más proveedores en esta categoría.</p>
                ) : (
                  filteredCompatible.map((match) => (
                    <CompatibleRow key={match.id} match={match} />
                  ))
                )}
              </div>
            </section>
          </aside>
        </div>
      )}
      {matches.length > 0 && (
        <div className="mt-8">
          <InviteDistributorCard compact />
        </div>
      )}
    </Page>
  );
}

function FilterChip({
  active,
  children,
  onClick,
}: {
  active: boolean;
  children: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`whitespace-nowrap rounded-full px-3 py-1 text-xs font-medium ${
        active
          ? "bg-primary text-on-primary"
          : "border border-line bg-surface-container text-ink hover:bg-surface-low"
      }`}
    >
      {children}
    </button>
  );
}

function AcceptedCard({ match }: { match: HostelryMatch }) {
  const distributor = match.distributor;
  return (
    <div className="rounded-xl border border-line bg-surface p-4 shadow-soft md:p-6">
      <div className="mb-3 flex items-start justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-lg border border-line bg-surface-container text-primary">
            <Icon name="storefront" />
          </div>
          <div>
            <h3 className="text-sm font-bold text-ink">{distributorName(distributor)}</h3>
            <div className="mt-0.5">
              <RatingMini rating={distributor.rating} />
            </div>
          </div>
        </div>
        {distributor.catalogAvailable && (
          <span className="inline-flex items-center gap-1 rounded border border-line bg-surface-container px-2 py-0.5 text-xs text-ink">
            <Icon name="description" className="text-sm" />
            Catálogo
          </span>
        )}
      </div>
      <div className="mb-4 flex flex-wrap gap-2">
        {match.needs.map((need) => (
          <CategoryChip key={need.id}>{need.category.name}</CategoryChip>
        ))}
      </div>
      {(distributor.phone || distributor.email) && (
        <div className="flex flex-col gap-2 border-t border-line pt-3">
          {distributor.phone && (
            <a className="flex items-center gap-2 text-sm text-muted hover:text-primary" href={`tel:${distributor.phone}`}>
              <Icon name="call" className="text-lg" />
              {distributor.phone}
            </a>
          )}
          {distributor.email && (
            <a className="flex items-center gap-2 text-sm text-muted hover:text-primary" href={`mailto:${distributor.email}`}>
              <Icon name="mail" className="text-lg" />
              {distributor.email}
            </a>
          )}
        </div>
      )}
      <Link className="mt-4 inline-block text-sm font-semibold text-primary hover:underline" to={`/app/matches/${match.id}`}>
        Ver perfil
      </Link>
    </div>
  );
}

function CompatibleRow({ match }: { match: HostelryMatch }) {
  const distributor = match.distributor;
  return (
    <div className="border-b border-line p-4 last:border-b-0 hover:bg-surface-low">
      <div className="mb-2 flex items-start justify-between">
        <div>
          <h3 className="text-sm font-bold text-ink">{distributorName(distributor)}</h3>
          <div className="mt-1 flex flex-wrap items-center gap-1 text-xs text-muted">
            <RatingMini rating={distributor.rating} />
            {distributor.city && (
              <>
                <span className="text-line">·</span>
                <span>{distributor.city}</span>
              </>
            )}
          </div>
        </div>
        {distributor.catalogAvailable && (
          <span className="rounded border border-line bg-surface-container px-1.5 py-0.5" title="Catálogo PDF">
            <Icon name="picture_as_pdf" className="text-sm" />
          </span>
        )}
      </div>
      <div className="mb-3">
        <DeliveryTerms distributor={distributor} compact />
      </div>
      <div className="mb-3 flex flex-wrap gap-1.5">
        {match.needs.map((need) => (
          <span key={need.id} className="rounded bg-surface-container px-1.5 py-0.5 text-[11px] font-medium text-muted">
            {need.category.name}
          </span>
        ))}
      </div>
      <Link
        to={`/app/matches/${match.id}`}
        className="flex w-full items-center justify-center gap-1 rounded-lg border border-line bg-surface-container py-1.5 text-sm font-semibold text-ink hover:bg-surface-low"
      >
        <Icon name="add_link" className="text-lg" />
        Conectar
      </Link>
    </div>
  );
}
