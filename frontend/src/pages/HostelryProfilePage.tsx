import { useEffect, useState, type FormEvent } from "react";
import { CircleMarker, MapContainer, TileLayer, useMapEvents } from "react-leaflet";
import { api, errorMessage } from "../api/client";
import type { CatalogItem, HostelryResponse } from "../api/types";
import { AccountPrivacyCard } from "../components/AccountPrivacyCard";
import { AuthImage } from "../components/AuthImage";
import { Icon } from "../components/Icon";
import { Card, ErrorBanner, Field, Form, Page, PrimaryButton, SecondaryButton, inputClass } from "../components/ui";
import "leaflet/dist/leaflet.css";

function LocationPicker({
  lat,
  lng,
  onChange,
}: {
  lat: number;
  lng: number;
  onChange: (lat: number, lng: number) => void;
}) {
  useMapEvents({
    click(event) {
      onChange(event.latlng.lat, event.latlng.lng);
    },
  });
  return (
    <CircleMarker
      center={[lat, lng]}
      radius={10}
      pathOptions={{ color: "#284434", fillColor: "#c9ead3", fillOpacity: 1 }}
    />
  );
}

export function HostelryProfilePage() {
  const [types, setTypes] = useState<CatalogItem[]>([]);
  const [profile, setProfile] = useState<HostelryResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);
  const [form, setForm] = useState({
    tradeName: "",
    establishmentTypeId: "",
    latitude: 42.4317,
    longitude: -8.6446,
    address: "",
    city: "Pontevedra",
    province: "Pontevedra",
    contactName: "",
    phone: "",
    email: "",
    bio: "",
  });

  function applyProfile(next: HostelryResponse) {
    setProfile(next);
    setForm({
      tradeName: next.tradeName,
      establishmentTypeId: next.establishmentType.id,
      latitude: next.latitude,
      longitude: next.longitude,
      address: next.address ?? "",
      city: next.city,
      province: next.province,
      contactName: next.contactName,
      phone: next.phone,
      email: next.email,
      bio: next.bio ?? "",
    });
  }

  useEffect(() => {
    api<CatalogItem[]>("/catalog/establishment-types").then((items) => {
      setTypes(items);
      setForm((f) => ({ ...f, establishmentTypeId: f.establishmentTypeId || items[0]?.id || "" }));
    });
    api<HostelryResponse>("/hostelries/me")
      .then(applyProfile)
      .catch(() => undefined);
  }, []);

  function locate() {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition((pos) => {
      setForm((current) => ({
        ...current,
        latitude: pos.coords.latitude,
        longitude: pos.coords.longitude,
      }));
    });
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setSaved(false);
    if (!form.establishmentTypeId) {
      setError("Elige el tipo de establecimiento.");
      return;
    }
    const payload = {
      ...form,
      tradeName: form.tradeName.trim(),
      city: form.city.trim(),
      province: form.province.trim(),
      address: form.address.trim(),
      contactName: form.contactName.trim(),
      phone: form.phone.trim(),
      email: form.email.trim().toLowerCase(),
      bio: form.bio.trim(),
    };
    try {
      applyProfile(await api<HostelryResponse>("/hostelries/me", {
        method: "PUT",
        body: JSON.stringify(payload),
      }));
      setSaved(true);
    } catch (err) {
      setError(errorMessage(err, "No se pudo guardar"));
    }
  }

  async function upload(path: string, file: File) {
    setError(null);
    const data = new FormData();
    data.append("file", file);
    try {
      applyProfile(await api<HostelryResponse>(path, { method: "POST", body: data }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo subir la imagen"));
    }
  }

  async function removePhoto(photoId: string) {
    setError(null);
    try {
      applyProfile(await api<HostelryResponse>(`/hostelries/me/photos/${photoId}`, { method: "DELETE" }));
    } catch (err) {
      setError(errorMessage(err, "No se pudo borrar la foto"));
    }
  }

  return (
    <Page
      title="Tu negocio"
      subtitle="Así te ven los proveedores compatibles: foto, bio y galería. El teléfono sigue oculto hasta que acepten la conexión."
    >
      <Card className="overflow-hidden p-0 md:p-0">
        <div className="relative h-40 bg-surface-container md:h-52">
          {profile?.hasCover ? (
            <AuthImage path="/hostelries/me/media/cover" alt="" className="h-full w-full object-cover" />
          ) : (
            <div className="flex h-full items-center justify-center text-muted">
              <Icon name="image" className="text-4xl" />
            </div>
          )}
          <label className="absolute right-4 top-4 cursor-pointer rounded-full bg-surface/90 px-3 py-1.5 text-xs font-semibold text-ink shadow-soft">
            Cambiar portada
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              className="hidden"
              onChange={(event) => {
                const file = event.target.files?.[0];
                if (file) void upload("/hostelries/me/cover", file);
                event.target.value = "";
              }}
            />
          </label>
        </div>
        <div className="px-5 pb-6 md:px-8">
          <div className="-mt-12 mb-4 flex items-end gap-4">
            <label className="relative cursor-pointer">
              <div className="h-24 w-24 overflow-hidden rounded-full border-4 border-surface bg-surface-container">
                {profile?.hasAvatar ? (
                  <AuthImage path="/hostelries/me/media/avatar" alt="" className="h-full w-full object-cover" />
                ) : (
                  <div className="flex h-full items-center justify-center text-muted">
                    <Icon name="storefront" />
                  </div>
                )}
              </div>
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp"
                className="hidden"
                onChange={(event) => {
                  const file = event.target.files?.[0];
                  if (file) void upload("/hostelries/me/avatar", file);
                  event.target.value = "";
                }}
              />
            </label>
            <div className="pb-1">
              <h2 className="font-serif text-xl font-semibold text-ink">{form.tradeName || "Tu local"}</h2>
              <p className="text-sm text-muted">{form.city}{form.province ? `, ${form.province}` : ""}</p>
            </div>
          </div>
          {form.bio && <p className="mb-4 text-sm text-ink">{form.bio}</p>}
          <div className="grid grid-cols-3 gap-1">
            {(profile?.photoIds ?? []).map((photoId) => (
              <div key={photoId} className="relative aspect-square overflow-hidden rounded-md bg-surface-container">
                <AuthImage path={`/hostelries/me/media/photos/${photoId}`} alt="" className="h-full w-full object-cover" />
                <button
                  type="button"
                  className="absolute right-1 top-1 rounded-full bg-surface/90 p-1 text-muted hover:text-danger"
                  onClick={() => void removePhoto(photoId)}
                  aria-label="Quitar foto"
                >
                  <Icon name="close" className="text-sm" />
                </button>
              </div>
            ))}
            {(profile?.photoIds.length ?? 0) < 6 && (
              <label className="flex aspect-square cursor-pointer flex-col items-center justify-center gap-1 rounded-md border border-dashed border-line text-muted hover:bg-surface-low">
                <Icon name="add_a_photo" />
                <span className="text-xs font-medium">Añadir</span>
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  className="hidden"
                  onChange={(event) => {
                    const file = event.target.files?.[0];
                    if (file) void upload("/hostelries/me/photos", file);
                    event.target.value = "";
                  }}
                />
              </label>
            )}
          </div>
        </div>
      </Card>

      <Card>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          {saved && <p className="rounded-md bg-ok-bg px-3 py-2 text-sm text-ok">Perfil guardado.</p>}
          <Field label="Nombre comercial">
            <input className={inputClass} value={form.tradeName} onChange={(e) => setForm({ ...form, tradeName: e.target.value })} required />
          </Field>
          <Field label="Bio">
            <textarea
              className={`${inputClass} min-h-24`}
              maxLength={280}
              value={form.bio}
              onChange={(e) => setForm({ ...form, bio: e.target.value })}
              placeholder="Qué cocina o sirve este local. Lo ven los proveedores compatibles, sin tu teléfono."
            />
            <p className="text-xs text-muted">{form.bio.length}/280</p>
          </Field>
          <Field label="Tipo de establecimiento">
            <select
              className={inputClass}
              value={form.establishmentTypeId}
              onChange={(e) => setForm({ ...form, establishmentTypeId: e.target.value })}
              required
            >
              {types.length === 0 && <option value="">Cargando tipos…</option>}
              {types.map((t) => (
                <option key={t.id} value={t.id}>{t.name}</option>
              ))}
            </select>
          </Field>
          <div>
            <div className="mb-2 flex items-center justify-between">
              <p className="text-sm font-semibold text-ink">Ubicación</p>
              <SecondaryButton type="button" onClick={locate}>Usar mi ubicación</SecondaryButton>
            </div>
            <p className="mb-2 text-sm text-muted">Haz clic en el mapa para situar el negocio.</p>
            <div className="h-[420px] overflow-hidden rounded-xl border border-line">
              <MapContainer
                center={[form.latitude, form.longitude]}
                zoom={12}
                className="h-full w-full"
                aria-label="Haz clic para situar el negocio"
              >
                <TileLayer attribution="&copy; OpenStreetMap" url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
                <LocationPicker
                  lat={form.latitude}
                  lng={form.longitude}
                  onChange={(latitude, longitude) => setForm((current) => ({ ...current, latitude, longitude }))}
                />
              </MapContainer>
            </div>
          </div>
          <div className="grid gap-4 md:grid-cols-2">
            <Field label="Ciudad">
              <input className={inputClass} value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} required />
            </Field>
            <Field label="Provincia">
              <input className={inputClass} value={form.province} onChange={(e) => setForm({ ...form, province: e.target.value })} required />
            </Field>
          </div>
          <Field label="Dirección">
            <input className={inputClass} value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
          </Field>
          <Field label="Persona de contacto">
            <input className={inputClass} value={form.contactName} onChange={(e) => setForm({ ...form, contactName: e.target.value })} required />
          </Field>
          <Field label="Teléfono">
            <input className={inputClass} value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} required />
          </Field>
          <Field label="Email de contacto">
            <input className={inputClass} type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
          </Field>
          <PrimaryButton type="submit">Guardar</PrimaryButton>
        </Form>
      </Card>
      <AccountPrivacyCard />
    </Page>
  );
}
