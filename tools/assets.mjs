// Pipeline d'images : PNG bruts peints -> WebP optimisés dans public/assets.
// Usage : node tools/assets.mjs <dossier_des_png_bruts>
import sharp from 'sharp';
import { mkdirSync, existsSync } from 'node:fs';
import { join } from 'node:path';

const SRC = process.argv[2];
if (!SRC || !existsSync(SRC)) {
  console.error('Usage : node tools/assets.mjs <dossier>');
  process.exit(1);
}
const OUT = 'public/assets';
mkdirSync(OUT, { recursive: true });

/** id -> [largeur, qualité] */
const SPEC = { titre: [1600, 78], fin: [1600, 78], bois: [1024, 80] };
for (let i = 1; i <= 8; i++) SPEC[`m${i}`] = [720, 78];
for (const [id, [w, q]] of Object.entries(SPEC)) {
  const src = join(SRC, `${id}.png`);
  if (!existsSync(src)) { console.warn('manquant', id); continue; }
  await sharp(src).resize({ width: w }).webp({ quality: q }).toFile(join(OUT, `${id}.webp`));
}
console.log('ok');
