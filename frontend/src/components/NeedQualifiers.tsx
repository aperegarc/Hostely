import type { NeedResponse } from "../api/types";
import { spendLabel, switchReasonLabel, urgencyLabel } from "../lib/labels";
import { Badge } from "./ui";

/** Lead-quality signals the hostelero declared on a need. Renders nothing if none were given. */
export function NeedQualifiers({ need }: { need: NeedResponse }) {
  const urgency = urgencyLabel(need.urgency);
  const spend = spendLabel(need.monthlySpend);
  const reason = switchReasonLabel(need.switchReason);
  if (!urgency && !spend && !reason) return null;
  return (
    <div className="mt-2 flex flex-wrap gap-1.5">
      {urgency && <Badge tone={need.urgency === "NOW" ? "ok" : "neutral"}>{urgency}</Badge>}
      {spend && <Badge>{spend}</Badge>}
      {reason && <Badge>{reason}</Badge>}
    </div>
  );
}
