import type { NeedResponse } from "../api/types";
import { Icon } from "./Icon";
import { leadDetail, spendLabel, switchReasonLabel, urgencyLabel, volumeLabel } from "../lib/labels";
import { Badge } from "./ui";

/**
 * Lead-quality signals the hostelero declared on a need. Renders nothing if none were given.
 * With `detail`, also says how complete the order data is, so a distributor can judge the lead.
 */
export function NeedQualifiers({ need, detail = false }: { need: NeedResponse; detail?: boolean }) {
  const urgency = urgencyLabel(need.urgency);
  const spend = spendLabel(need.monthlySpend);
  const reason = switchReasonLabel(need.switchReason);
  const volume = volumeLabel(need);
  if (!urgency && !spend && !reason && !volume && !need.products) return null;
  const { filled, total } = leadDetail(need);
  return (
    <div className="mt-2 space-y-1.5">
      {volume && (
        <p className="flex items-start gap-1.5 text-sm font-semibold text-ink">
          <Icon name="inventory_2" className="!text-[18px] text-primary" />
          {volume}
        </p>
      )}
      {need.products && <p className="text-sm text-muted">{need.products}</p>}
      <div className="flex flex-wrap gap-1.5">
        {urgency && <Badge tone={need.urgency === "NOW" ? "ok" : "neutral"}>{urgency}</Badge>}
        {spend && <Badge>{spend}</Badge>}
        {reason && <Badge>{reason}</Badge>}
      </div>
      {detail && (
        <p className="flex items-center gap-1.5 text-xs text-muted">
          <span className="flex gap-0.5" aria-hidden>
            {Array.from({ length: total }, (_, index) => (
              <span key={index} className={`h-1.5 w-3 rounded-full ${index < filled ? "bg-primary" : "bg-line"}`} />
            ))}
          </span>
          Pedido detallado: {filled} de {total} datos
        </p>
      )}
    </div>
  );
}
