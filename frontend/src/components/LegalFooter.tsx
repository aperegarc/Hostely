import { Link } from "react-router-dom";

export function LegalFooter() {
  return (
    <p className="mt-6 text-center text-xs text-muted">
      <Link className="hover:text-ink hover:underline" to="/legal/aviso">Aviso legal</Link>
      {" · "}
      <Link className="hover:text-ink hover:underline" to="/legal/privacidad">Privacidad</Link>
      {" · "}
      <Link className="hover:text-ink hover:underline" to="/legal/terminos">Términos</Link>
      {" · "}
      <Link className="hover:text-ink hover:underline" to="/legal/cookies">Cookies</Link>
    </p>
  );
}
