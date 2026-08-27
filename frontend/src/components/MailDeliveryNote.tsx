import type { PublicOpportunity } from "../api/types";

export function MailDeliveryNote({ item }: { item: PublicOpportunity }) {
  if (!item.unlocked) {
    return null;
  }
  const inbox = item.mail?.inboxUrl || "http://localhost:8025";
  const sentTo = item.mail?.sentTo || item.contact?.email;
  const local = item.mail?.localCapture !== false;

  return (
    <div className="mt-2 space-y-1 text-sm text-muted">
      {local ? (
        <p>
          En local el correo <strong className="text-ink">no llega a Gmail</strong>. Mailpit acepta cualquier dirección
          inventada y la guarda en un buzón de desarrollo.
          {" "}
          <a className="font-semibold text-primary underline" href={inbox} target="_blank" rel="noreferrer">
            Abrir Mailpit
          </a>
        </p>
      ) : null}
      {item.introductionSent && sentTo ? (
        <p className="text-ok">
          Último envío correcto hacia <strong>{sentTo}</strong>
          {local ? " (solo visible en Mailpit)" : ""}.
        </p>
      ) : null}
    </div>
  );
}
