import { describe, expect, it } from "vitest";
import type { CreditPackage, CreditTransaction } from "../api/types";
import { balanceLevel, packSaving, pricePerCredit, transactionsToCsv, typeLabel } from "./credits";

const STARTER: CreditPackage = { id: "p1", name: "Starter", credits: 10, priceCents: 2900 };
const GROWTH: CreditPackage = { id: "p2", name: "Growth", credits: 50, priceCents: 9900 };
const BUSINESS: CreditPackage = { id: "p3", name: "Business", credits: 100, priceCents: 17900 };
const PACKS = [STARTER, GROWTH, BUSINESS];

function tx(overrides: Partial<CreditTransaction>): CreditTransaction {
  return {
    id: "t1",
    type: "PURCHASE",
    amount: 10,
    balanceAfter: 13,
    reference: null,
    createdAt: "2026-11-02T10:30:00Z",
    ...overrides,
  };
}

describe("pricePerCredit", () => {
  it("divides the pack price by its credits", () => {
    expect(pricePerCredit(STARTER)).toBeCloseTo(2.9);
    expect(pricePerCredit(BUSINESS)).toBeCloseTo(1.79);
  });

  it("returns null for packs without a price or credits", () => {
    expect(pricePerCredit({ id: "x", name: "A mano", credits: 10 })).toBeNull();
    expect(pricePerCredit({ id: "x", name: "A mano", credits: 10, priceCents: 0 })).toBeNull();
    expect(pricePerCredit({ id: "x", name: "Vacío", credits: 0, priceCents: 500 })).toBeNull();
  });
});

describe("packSaving", () => {
  it("compares every pack with the dearest credit on offer", () => {
    expect(packSaving(STARTER, PACKS)).toBeNull();
    expect(packSaving(GROWTH, PACKS)).toBe(32);
    expect(packSaving(BUSINESS, PACKS)).toBe(38);
  });

  it("shows nothing when there is nothing to compare with", () => {
    expect(packSaving(GROWTH, [GROWTH])).toBeNull();
    expect(packSaving({ id: "x", name: "A mano", credits: 10 }, PACKS)).toBeNull();
  });
});

describe("balanceLevel", () => {
  it("flags an empty wallet when a connection can no longer be accepted", () => {
    expect(balanceLevel(0, 1)).toBe("empty");
    expect(balanceLevel(1, 2)).toBe("empty");
  });

  it("flags a low wallet when only a couple of connections are left", () => {
    expect(balanceLevel(1, 1)).toBe("low");
    expect(balanceLevel(2, 1)).toBe("low");
    expect(balanceLevel(3, 1)).toBe("ok");
    expect(balanceLevel(4, 2)).toBe("low");
  });

  it("stays quiet while the balance is unknown", () => {
    expect(balanceLevel(null, 1)).toBe("ok");
    expect(balanceLevel(undefined, 1)).toBe("ok");
  });
});

describe("typeLabel", () => {
  it("labels movements in Spanish", () => {
    expect(typeLabel("UNLOCK")).toBe("Conexión aceptada");
    expect(typeLabel("REFUND")).toBe("Devolución");
    expect(typeLabel("OTRO")).toBe("OTRO");
  });
});

describe("transactionsToCsv", () => {
  it("writes a header and one line per movement, ready for a Spanish spreadsheet", () => {
    const csv = transactionsToCsv([
      tx({ id: "a", type: "PURCHASE", amount: 50, balanceAfter: 53, reference: "Pack Growth" }),
      tx({ id: "b", type: "UNLOCK", amount: -1, balanceAfter: 52 }),
    ]);
    expect(csv.split("\r\n")).toEqual([
      "Fecha;Concepto;Referencia;Créditos;Saldo",
      "2026-11-02;Compra;Pack Growth;50;53",
      "2026-11-02;Conexión aceptada;;-1;52",
    ]);
  });

  it("quotes separators and neutralises spreadsheet formulas", () => {
    const csv = transactionsToCsv([tx({ reference: 'Pack "Pro"; extra' }), tx({ reference: "=HYPERLINK(1)" })]);
    const lines = csv.split("\r\n");
    expect(lines[1]).toBe('2026-11-02;Compra;"Pack ""Pro""; extra";10;13');
    expect(lines[2]).toBe("2026-11-02;Compra;'=HYPERLINK(1);10;13");
  });
});
