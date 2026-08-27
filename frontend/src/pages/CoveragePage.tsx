import { useEffect, useState } from "react";
import { MapContainer, Polygon, TileLayer, useMapEvents, ZoomControl } from "react-leaflet";
import { Link } from "react-router-dom";
import { api, ApiError, errorMessage } from "../api/client";
import type { CatalogItem, CoverageAreaResponse, DistributorResponse } from "../api/types";
import { Icon } from "../components/Icon";
import { ErrorBanner, Field, inputClass, PrimaryButton, SecondaryButton } from "../components/ui";
import "leaflet/dist/leaflet.css";

type LngLat = [number, number];

function ClickDrawer({ points, onAdd }: { points: LngLat[]; onAdd: (p: LngLat) => void }) {
  useMapEvents({
    click(event) {
      onAdd([event.latlng.lng, event.latlng.lat]);
    },
  });
  if (points.length === 0) return null;
  const latLngs = points.map(([lng, lat]) => [lat, lng] as [number, number]);
  return <Polygon positions={latLngs} pathOptions={{ color: "#284434", fillColor: "#c9ead3", fillOpacity: 0.4 }} />;
}

function toggle(ids: string[], id: string) {
  return ids.includes(id) ? ids.filter((item) => item !== id) : [...ids, id];
}

export function CoveragePage() {
  const [areas, setAreas] = useState<CoverageAreaResponse[]>([]);
  const [catalog, setCatalog] = useState<CatalogItem[]>([]);
  const [mode, setMode] = useState<"list" | "create" | "edit">("list");
  const [editing, setEditing] = useState<CoverageAreaResponse | null>(null);
  const [name, setName] = useState("");
  const [draft, setDraft] = useState<LngLat[]>([]);
  const [categoryIds, setCategoryIds] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [warnings, setWarnings] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);

  async function load() {
    const [nextAreas, profile] = await Promise.all([
      api<CoverageAreaResponse[]>("/distributor/coverage"),
      api<DistributorResponse>("/distributors/me"),
    ]);
    setAreas(nextAreas);
    setCatalog(profile.categories);
  }

  useEffect(() => {
    load().catch(() => undefined);
  }, []);

  function openCreate() {
    setMode("create");
    setEditing(null);
    setName("Nueva zona");
    setDraft([]);
    setCategoryIds(catalog.map((c) => c.id));
    setWarnings([]);
    setError(null);
  }

  function openEdit(area: CoverageAreaResponse) {
    setMode("edit");
    setEditing(area);
    setName(area.name);
    setDraft([]);
    setCategoryIds(area.categories.map((c) => c.id));
    setWarnings([]);
    setError(null);
  }

  function backToList() {
    setMode("list");
    setEditing(null);
    setDraft([]);
    setError(null);
    setWarnings([]);
  }

  async function saveCreate() {
    setError(null);
    setWarnings([]);
    if (draft.length < 3) {
      setError("Dibuja al menos 3 puntos en el mapa.");
      return;
    }
    if (categoryIds.length === 0) {
      setError("Elige al menos una categoría que se reparta en esta zona.");
      return;
    }
    const ring = [...draft, draft[0]];
    setBusy(true);
    try {
      const saved = await api<CoverageAreaResponse>("/distributor/coverage", {
        method: "POST",
        body: JSON.stringify({
          name,
          polygon: { type: "Polygon", coordinates: [ring] },
          categoryIds,
        }),
      });
      setWarnings(saved.warnings ?? []);
      setDraft([]);
      await load();
      setMode("list");
    } catch (err) {
      setError(err instanceof ApiError ? errorMessage(err, "No se pudo guardar la zona") : "No se pudo guardar la zona");
    } finally {
      setBusy(false);
    }
  }

  async function saveEdit() {
    if (!editing) return;
    if (categoryIds.length === 0) {
      setError("Cada zona debe repartir al menos una categoría.");
      return;
    }
    setError(null);
    setBusy(true);
    try {
      const saved = await api<CoverageAreaResponse>(`/distributor/coverage/${editing.id}`, {
        method: "PUT",
        body: JSON.stringify({
          name,
          polygon: editing.polygon,
          categoryIds,
        }),
      });
      setWarnings(saved.warnings ?? []);
      await load();
      setMode("list");
    } catch (err) {
      setError(err instanceof ApiError ? errorMessage(err, "No se pudieron guardar las categorías") : "No se pudieron guardar las categorías");
    } finally {
      setBusy(false);
    }
  }

  async function toggleActive(area: CoverageAreaResponse) {
    await api(`/distributor/coverage/${area.id}/${area.active ? "deactivate" : "activate"}`, { method: "POST" });
    await load();
  }

  async function remove(id: string) {
    await api(`/distributor/coverage/${id}`, { method: "DELETE" });
    await load();
    backToList();
  }

  const drawing = mode === "create";

  return (
    <div className="relative h-[calc(100dvh-8.5rem)] overflow-hidden md:h-[calc(100vh-4rem)]">
      <div className="absolute inset-0 z-0">
        <MapContainer
          center={[42.55, -8.1]}
          zoom={8}
          className="h-full w-full"
          zoomControl={false}
        >
          <TileLayer attribution="&copy; OpenStreetMap" url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
          <ZoomControl position="bottomright" />
          {areas.filter((a) => a.active).map((area) => (
            <Polygon
              key={area.id}
              positions={area.polygon.coordinates[0].map(([lng, lat]) => [lat, lng] as [number, number])}
              pathOptions={{
                color: editing?.id === area.id ? "#284434" : "#625e59",
                fillColor: editing?.id === area.id ? "#c9ead3" : "#e8e1db",
                fillOpacity: 0.5,
              }}
            />
          ))}
          {drawing && <ClickDrawer points={draft} onAdd={(p) => setDraft((d) => [...d, p])} />}
        </MapContainer>
      </div>
      <div className="pointer-events-none absolute inset-x-4 top-4 z-[1000] flex max-h-[calc(100vh-7rem)] flex-col md:bottom-auto md:right-auto md:w-[420px]">
        <div className="pointer-events-auto flex max-h-full flex-col overflow-hidden rounded-xl border border-line bg-surface shadow-lg">
          <div className="flex items-center justify-between border-b border-line p-6">
            <div>
              <h1 className="font-serif text-xl font-semibold text-ink">Zonas de cobertura</h1>
              <p className="mt-1 text-sm text-muted">Gestiona tus áreas de reparto</p>
            </div>
            {mode === "list" && (
              <button
                type="button"
                className="flex h-10 w-10 items-center justify-center rounded-md bg-primary text-on-primary shadow-soft"
                title="Dibujar nueva zona"
                onClick={openCreate}
              >
                <Icon name="add" />
              </button>
            )}
          </div>
          <div className="flex-1 overflow-y-auto p-4">
            <ErrorBanner message={error} />
            {warnings.map((warning) => (
              <p key={warning} className="mb-3 rounded-md border border-wait/20 bg-wait-bg px-3 py-2 text-sm text-wait">
                {warning}
              </p>
            ))}
            {catalog.length === 0 && (
              <p className="mb-3 text-sm text-wait">
                Primero marca qué vendes en{" "}
                <Link className="font-semibold underline" to="/app/profile">Escaparate</Link>.
              </p>
            )}
            {mode === "list" && (
              <div className="flex flex-col gap-4">
                {areas.length === 0 && (
                  <p className="text-sm text-muted">Aún no hay zonas. Pulsa + y dibuja un polígono en el mapa.</p>
                )}
                {areas.map((area) => (
                  <button
                    type="button"
                    key={area.id}
                    className="flex flex-col gap-3 rounded-md border border-line bg-surface p-4 text-left shadow-soft hover:bg-surface-low"
                    onClick={() => openEdit(area)}
                  >
                    <div className="flex items-start justify-between">
                      <span className="flex items-center gap-2 text-sm font-semibold text-ink">
                        <Icon name="share_location" filled className="text-primary" />
                        {area.name}
                      </span>
                      <span className="text-xs text-muted">{area.active ? "Activa" : "Inactiva"}</span>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {area.categories.map((category) => (
                        <span key={category.id} className="rounded-full border border-line bg-surface-container px-2.5 py-1 text-xs font-medium">
                          {category.name}
                        </span>
                      ))}
                    </div>
                    <p className="flex items-center gap-1 text-sm text-muted">
                      <Icon name="square_foot" className="text-base" />
                      Aprox. {Math.round(area.areaKm2)} km²
                    </p>
                  </button>
                ))}
              </div>
            )}
            {mode !== "list" && (
              <div className="flex flex-col gap-6">
                <div className="flex items-center gap-3 border-b border-line pb-2">
                  <button type="button" className="rounded-md p-1 hover:bg-surface-container" onClick={backToList}>
                    <Icon name="arrow_back" />
                  </button>
                  <h2 className="font-serif text-xl font-semibold text-ink">
                    {mode === "create" ? "Dibujar nueva zona" : "Editando zona"}
                  </h2>
                </div>
                {mode === "create" && (
                  <p className="text-sm text-muted">
                    Haz clic en el mapa para dibujar. Mínimo 3 puntos.
                    {draft.length > 0 ? ` Puntos: ${draft.length}.` : ""}
                  </p>
                )}
                <Field label="Nombre de la zona">
                  <input className={inputClass} value={name} onChange={(e) => setName(e.target.value)} />
                </Field>
                <div>
                  <p className="text-sm font-semibold text-ink">Categorías habilitadas</p>
                  <p className="mb-2 text-sm text-muted">Tipos de producto que reparte esta área (de tu escaparate).</p>
                  <div className="flex flex-wrap gap-2">
                    {catalog.map((category) => {
                      const selected = categoryIds.includes(category.id);
                      return (
                        <button
                          type="button"
                          key={category.id}
                          onClick={() => setCategoryIds((current) => toggle(current, category.id))}
                          className={`flex items-center gap-1 rounded-full border px-3 py-1.5 text-sm font-semibold ${
                            selected
                              ? "border-primary-container bg-primary-container text-on-primary"
                              : "border-line bg-surface text-ink hover:bg-surface-container"
                          }`}
                        >
                          {selected && <Icon name="check" filled className="text-lg" />}
                          {category.name}
                        </button>
                      );
                    })}
                  </div>
                </div>
                <div className="flex gap-3 border-t border-line pt-4">
                  <SecondaryButton className="flex-1" onClick={backToList}>Cancelar</SecondaryButton>
                  {mode === "create" ? (
                    <PrimaryButton className="flex-1" disabled={busy} onClick={() => void saveCreate()}>
                      Guardar zona
                    </PrimaryButton>
                  ) : (
                    <PrimaryButton className="flex-1" disabled={busy} onClick={() => void saveEdit()}>
                      Guardar
                    </PrimaryButton>
                  )}
                </div>
                {mode === "create" && draft.length > 0 && (
                  <SecondaryButton onClick={() => setDraft((d) => d.slice(0, -1))}>Deshacer último punto</SecondaryButton>
                )}
                {editing && (
                  <div className="flex gap-3 text-sm">
                    <button type="button" className="text-primary underline" onClick={() => void toggleActive(editing)}>
                      {editing.active ? "Desactivar" : "Activar"}
                    </button>
                    <button type="button" className="text-danger underline" onClick={() => void remove(editing.id)}>
                      Eliminar
                    </button>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
