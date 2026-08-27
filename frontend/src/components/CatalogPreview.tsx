import { useEffect, useState } from "react";
import { apiBlob, errorMessage } from "../api/client";

export function CatalogPreview({
  distributorId,
  filename,
}: {
  distributorId: string;
  filename?: string | null;
}) {
  const [url, setUrl] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let objectUrl: string | null = null;
    let cancelled = false;
    apiBlob(`/distributors/${distributorId}/catalog`)
      .then((blob) => {
        if (cancelled) return;
        objectUrl = URL.createObjectURL(blob);
        setUrl(objectUrl);
      })
      .catch((err) => {
        if (!cancelled) setError(errorMessage(err, "No se pudo cargar el catálogo"));
      });
    return () => {
      cancelled = true;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [distributorId]);

  if (error) {
    return <p className="text-sm text-danger">{error}</p>;
  }
  if (!url) {
    return <p className="text-sm text-muted">Cargando catálogo…</p>;
  }
  return (
    <div className="space-y-2">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="text-sm font-medium">{filename ?? "Catálogo"}</p>
        <a className="text-sm font-semibold text-primary underline" href={url} download={filename ?? "catalogo.pdf"}>
          Descargar PDF
        </a>
      </div>
      <iframe title="Catálogo" src={url} className="h-[520px] w-full rounded-md border border-line bg-surface-low" />
    </div>
  );
}