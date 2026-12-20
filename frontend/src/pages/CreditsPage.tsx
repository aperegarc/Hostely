import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import type { CreditPackage, CreditTransaction, WalletResponse } from "../api/types";
import { Icon } from "../components/Icon";
import { LowBalanceNotice } from "../components/LowBalanceNotice";
import { EmptyState, ErrorBanner, PrimaryButton, SecondaryButton, Skeleton } from "../components/ui";
import { packSaving, pricePerCredit, transactionsToCsv, typeLabel } from "../lib/credits";

const euro = (amount: number) => amount.toLocaleString("es-ES", { style: "currency", currency: "EUR" });

function downloadCsv(txs: CreditTransaction[]) {
  // The BOM makes Excel read the accents as UTF-8.
  const blob = new Blob(["﻿", transactionsToCsv(txs)], { type: "text/csv;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = `movimientos-creditos-${new Date().toISOString().slice(0, 10)}.csv`;
  link.click();
  URL.revokeObjectURL(url);
}

function txIcon(type: string): string {
  if (type === "UNLOCK") return "arrow_upward";
  if (type === "REFUND") return "replay";
  return "arrow_downward";
}

function packBlurb(name: string): string {
  const lower = name.toLowerCase();
  if (lower.includes("starter")) return "Ideal para comenzar a explorar conexiones en tu zona.";
  if (lower.includes("growth")) return "Expande tu alcance con un volumen sólido de conexiones.";
  if (lower.includes("business")) return "Para operaciones a mayor escala.";
  return "Los otorga un administrador según vuestro acuerdo.";
}

function packPrice(pack: CreditPackage): string | null {
  if (!pack.priceCents || pack.priceCents <= 0) return null;
  return (pack.priceCents / 100).toLocaleString("es-ES", { style: "currency", currency: "EUR" });
}

export function CreditsPage() {
  const [params] = useSearchParams();
  const [wallet, setWallet] = useState<WalletResponse | null>(null);
  const [txs, setTxs] = useState<CreditTransaction[] | null>(null);
  const [packs, setPacks] = useState<CreditPackage[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [buyingId, setBuyingId] = useState<string | null>(null);
  const paid = params.get("paid") === "1";
  const canceled = params.get("canceled") === "1";

  useEffect(() => {
    Promise.all([
      api<WalletResponse>("/credits"),
      api<CreditTransaction[]>("/credits/transactions"),
      api<CreditPackage[]>("/credits/packages").catch(() => [] as CreditPackage[]),
    ])
      .then(([nextWallet, nextTxs, nextPacks]) => {
        setWallet(nextWallet);
        setTxs(nextTxs);
        setPacks(nextPacks);
      })
      .catch(() => {
        setWallet(null);
        setTxs([]);
        setPacks([]);
      });
  }, []);

  async function buy(pack: CreditPackage) {
    setError(null);
    setBuyingId(pack.id);
    try {
      const checkout = await api<{ url: string }>("/credits/checkout", {
        method: "POST",
        body: JSON.stringify({ packageId: pack.id }),
      });
      window.location.assign(checkout.url);
    } catch (err) {
      setError(errorMessage(err, "No se pudo abrir el pago"));
      setBuyingId(null);
    }
  }

  if (!txs) {
    return <Skeleton className="h-40" />;
  }

  const popularIndex = packs.length >= 2 ? 1 : -1;

  return (
    <div className="grid grid-cols-1 gap-8 md:grid-cols-12">
      <header className="md:col-span-12">
        <h1 className="font-serif text-2xl font-semibold tracking-tight text-ink md:text-[28px] md:leading-9">
          Panel de créditos
        </h1>
        <p className="mt-2 max-w-2xl text-muted">
          Un crédito abre un cliente. Compra un pack con tarjeta o pide créditos a un administrador.
        </p>
        {paid && (
          <p className="mt-3 rounded-lg border border-line bg-ok-bg px-4 py-3 text-sm text-ok">
            Pago recibido. El saldo se actualiza cuando Stripe confirma el webhook.
          </p>
        )}
        {canceled && (
          <p className="mt-3 rounded-lg border border-line bg-surface-bright px-4 py-3 text-sm text-muted">
            Has cancelado el pago. El saldo no ha cambiado.
          </p>
        )}
        <ErrorBanner message={error} />
        {wallet && (
          <div className="mt-3">
            <LowBalanceNotice
              balance={wallet.balance}
              unlockCost={wallet.unlockCost}
              freeUnlocks={wallet.featuredUnlocksFree}
              showLink={false}
            />
          </div>
        )}
      </header>

      <div className="flex flex-col gap-8 md:col-span-8">
        <section className="relative overflow-hidden rounded-xl border border-line bg-surface p-8 shadow-soft">
          <div className="pointer-events-none absolute -right-12 -top-12 opacity-5">
            <Icon name="monetization_on" filled className="text-[200px]" />
          </div>
          <h2 className="relative z-10 mb-4 text-sm font-semibold uppercase tracking-widest text-muted">
            Saldo actual
          </h2>
          <div className="relative z-10 flex items-baseline gap-2">
            <span className="font-serif text-5xl font-bold text-primary md:text-6xl">{wallet?.balance ?? 0}</span>
            <span className="text-lg text-muted">créditos</span>
          </div>
          <p className="relative z-10 mt-3 text-sm text-muted">
            Aceptar una conexión cuesta {wallet?.unlockCost ?? 1} crédito{(wallet?.unlockCost ?? 1) === 1 ? "" : "s"}
            {wallet?.featuredUnlocksFree ? " (vitrina activa: ahora es 0)." : "."}
            Destacar cuesta {wallet?.adCost ?? 10} créditos y dura {wallet?.adDurationDays ?? 7} días: los hosteleros ven la oferta, no tu teléfono, y las conexiones de esa semana van incluidas.
          </p>
          <div className="relative z-10 mt-6">
            <p className="text-sm text-muted">Elige un pack en la vitrina de packs para pagar con tarjeta.</p>
          </div>
          <p className="relative z-10 mt-4 text-sm">
            <Link className="font-semibold text-primary hover:underline" to="/app/ads">Destacar en vitrina de hosteleros</Link>
          </p>
        </section>

        <section className="flex flex-col overflow-hidden rounded-xl border border-line bg-surface shadow-soft">
          <div className="flex items-center justify-between border-b border-line bg-surface-bright p-6">
            <h3 className="font-serif text-xl font-semibold text-ink">Movimientos</h3>
            {txs.length > 0 && (
              <SecondaryButton onClick={() => downloadCsv(txs)}>Descargar CSV</SecondaryButton>
            )}
          </div>
          {txs.length === 0 ? (
            <div className="p-6">
              <EmptyState title="Sin movimientos">
                Cuando un admin otorgue créditos o aceptes una conexión, aparecerán aquí.
              </EmptyState>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left">
                <thead>
                  <tr className="border-b border-line">
                    <th className="px-6 py-4 text-sm font-semibold text-muted">Fecha</th>
                    <th className="px-6 py-4 text-sm font-semibold text-muted">Concepto</th>
                    <th className="px-6 py-4 text-right text-sm font-semibold text-muted">Créditos</th>
                  </tr>
                </thead>
                <tbody>
                  {txs.map((tx) => {
                    const positive = tx.amount > 0;
                    return (
                      <tr key={tx.id} className="border-b border-line last:border-b-0 hover:bg-surface-low">
                        <td className="whitespace-nowrap px-6 py-4 text-sm text-muted">
                          {new Date(tx.createdAt).toLocaleDateString("es-ES", {
                            day: "numeric",
                            month: "short",
                            year: "numeric",
                          })}
                        </td>
                        <td className="px-6 py-4">
                          <div className="flex items-center gap-2">
                            <Icon
                              name={txIcon(tx.type)}
                              className={`text-lg ${positive ? "text-ok" : "text-danger"}`}
                            />
                            <span className="text-ink">{typeLabel(tx.type)}</span>
                          </div>
                          {tx.reference && (
                            <span className="mt-1 block text-sm text-muted">{tx.reference}</span>
                          )}
                        </td>
                        <td className={`whitespace-nowrap px-6 py-4 text-right text-sm font-semibold ${positive ? "text-ok" : "text-danger"}`}>
                          {positive ? "+" : ""}{tx.amount}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>

      <aside className="flex flex-col gap-6 md:col-span-4">
        <div className="relative rounded-xl border border-line bg-surface-low p-6 shadow-soft">
          <div className="mb-6 flex items-start justify-between">
            <h3 className="font-serif text-xl font-semibold text-ink">Vitrina de packs</h3>
            <Icon name="inventory_2" filled className="text-muted" />
          </div>
          {packs.length === 0 ? (
            <p className="text-sm text-muted">No hay packs definidos ahora mismo.</p>
          ) : (
            <div className="flex flex-col gap-4">
              {packs.map((pack, index) => (
                <div
                  key={pack.id}
                  className={`relative overflow-hidden rounded-lg border bg-surface p-4 shadow-soft ${
                    index === popularIndex ? "border-2 border-primary-fixed" : "border-line"
                  }`}
                >
                  {index === popularIndex && (
                    <div className="absolute right-0 top-0 rounded-bl-lg bg-primary-fixed px-3 py-1 text-xs font-medium text-primary">
                      Popular
                    </div>
                  )}
                  <div className="mb-2 flex items-center justify-between">
                    <span className="text-sm font-bold text-ink">{pack.name}</span>
                  </div>
                  <div className="mb-1 font-serif text-2xl font-semibold text-primary">
                    {pack.credits}{" "}
                    <span className="text-sm font-normal text-muted">créditos</span>
                  </div>
                  <p className="text-sm text-muted">{packBlurb(pack.name)}</p>
                  {packPrice(pack) && (
                    <p className="mt-2 text-sm font-semibold text-ink">
                      {packPrice(pack)} <span className="font-normal text-muted">+ IVA · con factura</span>
                    </p>
                  )}
                  {pricePerCredit(pack) !== null && (
                    <p className="text-sm text-muted">
                      {euro(pricePerCredit(pack)!)} por crédito
                      {packSaving(pack, packs) !== null && (
                        <strong className="ml-1 text-ok">· ahorras un {packSaving(pack, packs)} %</strong>
                      )}
                    </p>
                  )}
                  <div className="mt-3">
                    <PrimaryButton
                      className="w-full"
                      disabled={buyingId === pack.id}
                      onClick={() => void buy(pack)}
                    >
                      {buyingId === pack.id ? "Abriendo Stripe…" : "Comprar"}
                    </PrimaryButton>
                  </div>
                </div>
              ))}
            </div>
          )}
          <div className="mt-6 flex items-start gap-3 rounded-lg border border-line bg-surface-bright p-4">
            <Icon name="info" className="mt-0.5 text-xl text-muted" />
            <p className="text-sm text-muted">
              <strong className="text-ink">Nota:</strong> en producción el pago es Stripe Checkout. Si ves que no está configurado, un administrador puede otorgar el pack a mano.
            </p>
          </div>
        </div>
      </aside>
    </div>
  );
}
