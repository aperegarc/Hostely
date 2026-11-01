import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { usedIconNames } from "./iconNames";

const src = join(__dirname, "..");

describe("iconos", () => {
  it("la fuente recortada incluye todos los iconos que usa la app (si falla: npm run icons)", () => {
    const shipped: string[] = JSON.parse(readFileSync(join(src, "icons.json"), "utf8"));
    const missing = usedIconNames(src).filter((name) => !shipped.includes(name));
    expect(missing).toEqual([]);
  });
});
