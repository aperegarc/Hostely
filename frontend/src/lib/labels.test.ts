import { describe, expect, it } from "vitest";
import {
  distributorName,
  matchStatusLabel,
  needStatusLabel,
  spendLabel,
  switchReasonLabel,
  urgencyLabel,
  volumeLabel,
} from "./labels";

describe("labels", () => {
  it("labels lead qualifiers and returns null when absent", () => {
    expect(urgencyLabel("NOW")).toBe("Lo necesito ya");
    expect(spendLabel("OVER_3000")).toBe("> 3.000 €/mes");
    expect(switchReasonLabel("SERVICE")).toBe("Mal servicio actual");
    expect(urgencyLabel(null)).toBeNull();
    expect(spendLabel(undefined)).toBeNull();
  });

  it("labels every need and match status in Spanish", () => {
    for (const status of ["DRAFT", "ACTIVE", "CLOSED", "EXPIRED"]) {
      expect(needStatusLabel(status)).not.toBe(status);
    }
    for (const status of ["OPEN", "INTERESTED", "UNLOCKED", "CONTACTED", "CLOSED"]) {
      expect(matchStatusLabel(status)).not.toBe(status);
    }
  });

  it("turns the order volume into a monthly figure", () => {
    expect(volumeLabel({ volumeAmount: 6, volumeUnit: "KG", deliveryFrequency: "WEEKLY" })).toBe("6 kg por semana · ≈ 26 kg/mes");
    expect(volumeLabel({ volumeAmount: 1, volumeUnit: "KEGS", deliveryFrequency: "MONTHLY" })).toBe("1 barril por mes");
    expect(volumeLabel({ volumeAmount: 40, volumeUnit: "BOXES", deliveryFrequency: null })).toBe("40 cajas por pedido");
    expect(volumeLabel({ volumeAmount: null, volumeUnit: null, deliveryFrequency: "DAILY" })).toBeNull();
  });

  it("shows the distributor alias until the connection reveals the name", () => {
    expect(distributorName({ companyName: null, alias: "Distribuidor de bebidas · Vigo" })).toBe("Distribuidor de bebidas · Vigo");
    expect(distributorName({ companyName: "Distribuciones Atlántico", alias: "Distribuidor de bebidas · Vigo" })).toBe("Distribuciones Atlántico");
  });
});
