import { describe, expect, it } from "vitest";
import { matchStatusLabel, needStatusLabel, spendLabel, switchReasonLabel, urgencyLabel } from "./labels";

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
});
