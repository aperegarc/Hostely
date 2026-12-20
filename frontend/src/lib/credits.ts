import type { CreditPackage, CreditTransaction } from "../api/types";

export function typeLabel(type: string): string {
  if (type === "GRANT") return "Otorgado";
  if (type === "UNLOCK") return "Conexión aceptada";
  if (type === "REFUND") return "Devolución";
  if (type === "PURCHASE") return "Compra";
  if (type === "PROMO") return "Vitrina destacada";
  if (type === "ADJUSTMENT") return "Ajuste";
  return type;
}

/** Euros per credit, or null when the pack has no price (granted by hand) or no credits. */
export function pricePerCredit(pack: CreditPackage): number | null {
  if (!pack.priceCents || pack.priceCents <= 0 || pack.credits <= 0) return null;
  return pack.priceCents / 100 / pack.credits;
}

/** Percentage saved per credit against the dearest priced pack, or null when there is nothing to show. */
export function packSaving(pack: CreditPackage, packs: CreditPackage[]): number | null {
  const own = pricePerCredit(pack);
  const all = packs.map(pricePerCredit).filter((price): price is number => price !== null);
  if (own === null || all.length < 2) return null;
  const saving = Math.round((1 - own / Math.max(...all)) * 100);
  return saving > 0 ? saving : null;
}

export type BalanceLevel = "ok" | "low" | "empty";

/** "empty": cannot accept another connection. "low": only a couple left. Unknown balances stay quiet. */
export function balanceLevel(balance: number | null | undefined, unlockCost: number): BalanceLevel {
  if (balance === null || balance === undefined) return "ok";
  if (balance < unlockCost) return "empty";
  if (balance <= unlockCost * 2) return "low";
  return "ok";
}

function csvCell(value: string): string {
  // A cell starting with = + - @ would run as a formula when opened in a spreadsheet.
  const safe = /^[=+\-@]/.test(value) ? `'${value}` : value;
  return /[;"\r\n]/.test(safe) ? `"${safe.replace(/"/g, '""')}"` : safe;
}

/** Movements as CSV with ";" separators, the default for Spanish spreadsheets. */
export function transactionsToCsv(txs: CreditTransaction[]): string {
  const rows = txs.map((tx) =>
    [
      tx.createdAt.slice(0, 10),
      csvCell(typeLabel(tx.type)),
      csvCell(tx.reference ?? ""),
      String(tx.amount),
      String(tx.balanceAfter),
    ].join(";"),
  );
  return ["Fecha;Concepto;Referencia;Créditos;Saldo", ...rows].join("\r\n");
}
