import type { RatingSummary } from "../api/types";
import { Icon } from "./Icon";

export function RatingView({ rating }: { rating?: RatingSummary | null }) {
  const count = rating?.count ?? 0;
  if (count === 0) {
    return <p className="text-sm text-muted">Sin valoraciones aún</p>;
  }
  const label = rating?.average == null
    ? "—"
    : rating.average.toLocaleString("es-ES", { minimumFractionDigits: 1, maximumFractionDigits: 1 });
  return (
    <p className="inline-flex items-center gap-1 text-sm">
      <Icon name="star" filled className="text-base text-primary-container" />
      <span className="font-semibold">{label}</span>
      <span className="text-muted"> · {count} {count === 1 ? "valoración" : "valoraciones"}</span>
    </p>
  );
}

export function RatingMini({ rating }: { rating?: RatingSummary | null }) {
  const count = rating?.count ?? 0;
  if (count === 0) {
    return <span className="text-xs text-muted">Sin valoraciones</span>;
  }
  const label = rating?.average == null
    ? "—"
    : rating.average.toLocaleString("es-ES", { minimumFractionDigits: 1, maximumFractionDigits: 1 });
  return (
    <span className="inline-flex items-center gap-0.5 text-xs text-muted">
      <Icon name="star" filled className="text-sm text-primary-container" />
      {label}
    </span>
  );
}

export function RatingPicker({
  value,
  disabled,
  onChange,
}: {
  value?: number | null;
  disabled?: boolean;
  onChange: (score: number) => void;
}) {
  return (
    <div className="flex flex-wrap items-center gap-1">
      {[1, 2, 3, 4, 5].map((score) => {
        const active = (value ?? 0) >= score;
        return (
          <button
            key={score}
            type="button"
            disabled={disabled}
            aria-label={`${score} de 5`}
            onClick={() => onChange(score)}
            className={`leading-none disabled:opacity-50 ${active ? "text-wait" : "text-line"}`}
          >
            <Icon name="star" filled={active} className="text-2xl" />
          </button>
        );
      })}
    </div>
  );
}
