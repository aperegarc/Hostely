import type { DistributorPublic } from "../api/types";
import { DAY_OPTIONS, leadTimeLabel } from "../lib/labels";
import { Icon } from "./Icon";

/**
 * Cómo reparte un distribuidor: lo que permite al hostelero comparar ofertas sin saber
 * todavía quién es cada uno.
 */
export function DeliveryTerms({
  distributor,
  compact = false,
}: {
  distributor: Pick<DistributorPublic, "deliveryDays" | "minOrderEuros" | "leadTime" | "products">;
  compact?: boolean;
}) {
  const days = distributor.deliveryDays ?? [];
  const lead = leadTimeLabel(distributor.leadTime);
  const hasMin = distributor.minOrderEuros !== null && distributor.minOrderEuros !== undefined;
  if (days.length === 0 && !lead && !hasMin) return null;
  return (
    <div className={compact ? "space-y-1.5 text-xs text-muted" : "space-y-3 text-sm"}>
      {days.length > 0 && (
        <div className="flex items-center gap-2">
          {!compact && <span className="w-28 shrink-0 text-muted">Días de reparto</span>}
          <span className="flex gap-1" aria-label={`Reparte ${DAY_OPTIONS.filter((d) => days.includes(d.value)).map((d) => d.label).join(", ")}`}>
            {DAY_OPTIONS.map((day) => {
              const on = days.includes(day.value);
              return (
                <span
                  key={day.value}
                  aria-hidden
                  className={`flex items-center justify-center rounded-md font-semibold ${
                    compact ? "h-5 w-5 text-[10px]" : "h-7 w-7 text-xs"
                  } ${on ? "bg-primary text-white" : "bg-surface-container text-muted/60"}`}
                >
                  {day.short}
                </span>
              );
            })}
          </span>
        </div>
      )}
      <div className={`flex flex-wrap ${compact ? "gap-x-3 gap-y-1" : "gap-x-6 gap-y-2"}`}>
        {hasMin && (
          <span className="inline-flex items-center gap-1">
            <Icon name="shopping_cart" className={compact ? "!text-[15px]" : "!text-[18px] text-primary"} />
            {distributor.minOrderEuros === 0 ? "Sin pedido mínimo" : `Pedido mínimo ${distributor.minOrderEuros} €`}
          </span>
        )}
        {lead && (
          <span className="inline-flex items-center gap-1">
            <Icon name="local_shipping" className={compact ? "!text-[15px]" : "!text-[18px] text-primary"} />
            Entrega {lead.toLowerCase()}
          </span>
        )}
        {compact && distributor.products.length > 0 && (
          <span className="inline-flex items-center gap-1">
            <Icon name="inventory_2" className="!text-[15px]" />
            {distributor.products.length} productos
          </span>
        )}
      </div>
    </div>
  );
}
