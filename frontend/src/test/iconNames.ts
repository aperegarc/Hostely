import { readdirSync, readFileSync, statSync } from "node:fs";
import { join } from "node:path";

/**
 * Nombres de Material Symbols que aparecen en el código. La fuente servida (public/fonts) solo trae
 * estos iconos, así que el test y `npm run icons` usan esta misma lista.
 */
const PATTERNS = [
  /<Icon\b[^>]*?\bname="([a-z0-9_]+)"/gs,
  /\bicon\s*[:=]\s*"([a-z0-9_]+)"/g,
  /<Icon\b[^>]*?\bname=\{[^}]*?\?\s*"([a-z0-9_]+)"\s*:\s*"([a-z0-9_]+)"/gs,
];

function sourceFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((entry) => {
    const path = join(dir, entry);
    if (statSync(path).isDirectory()) return entry === "test" ? [] : sourceFiles(path);
    return /\.tsx?$/.test(entry) && !/\.test\.tsx?$/.test(entry) ? [path] : [];
  });
}

export function usedIconNames(srcDir: string): string[] {
  const names = new Set<string>();
  for (const file of sourceFiles(srcDir)) {
    const text = readFileSync(file, "utf8");
    for (const pattern of PATTERNS) {
      for (const match of text.matchAll(pattern)) {
        for (const name of match.slice(1)) if (name) names.add(name);
      }
    }
    // Funciones como establishmentIcon() o txIcon(): todo lo que devuelven es un icono.
    for (const fn of text.matchAll(/function \w*[iI]con\([^)]*\)[^{]*\{([\s\S]*?)\n\}/g)) {
      for (const match of fn[1].matchAll(/return "([a-z0-9_]+)"/g)) names.add(match[1]);
    }
  }
  return [...names].sort();
}
