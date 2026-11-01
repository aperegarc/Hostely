// Regenera la fuente de iconos con solo los Material Symbols que usa la app.
// Uso: npm run icons (Node 22.18+ ejecuta TypeScript directamente).
import { writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { usedIconNames } from "../src/test/iconNames.ts";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const names = usedIconNames(join(root, "src"));
const css = await fetch(
  "https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@24,400,0..1,0"
    + `&icon_names=${names.join(",")}&display=block`,
  { headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/130.0 Safari/537.36" } },
).then((res) => res.text());
const url = css.match(/url\((https:[^)]+)\)/)?.[1];
if (!url) throw new Error(`Google Fonts no devolvió la fuente:\n${css}`);
const font = Buffer.from(await (await fetch(url)).arrayBuffer());
writeFileSync(join(root, "public", "fonts", "material-symbols-outlined.woff2"), font);
writeFileSync(join(root, "src", "icons.json"), `${JSON.stringify(names, null, 2)}\n`);
console.log(`${names.length} iconos, ${(font.length / 1024).toFixed(1)} KB`);
