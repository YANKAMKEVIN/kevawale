/**
 * Visages des adversaires de partie rapide (version 1.5) : chaque niveau a son emblème, une case
 * du plateau vue de dessus qui contient autant de graines que le niveau (une pour le Novice, six
 * pour le Grand Maître), cerclée de sa couleur. L'emblème remplace les initiales sur la carte de
 * choix, dans le bandeau de duel et sur la carte du joueur. Fonctions pures, testées dans
 * tests/unit/adversaire.test.ts.
 */

/** Couleur de chaque niveau, de la plus douce à la plus vive. Le nombre de graines porte aussi le niveau. */
export const ACCENTS = ['#5fa36a', '#3f8fb0', '#d9973f', '#c45a32', '#8a5cc4', '#c0392b'] as const;

export function accentNiveau(id: number): string {
  const i = Math.max(1, Math.min(ACCENTS.length, Math.round(id))) - 1;
  return ACCENTS[i] as string;
}

export interface Graine {
  x: number;
  y: number;
  /** Angle de la graine (degrés). */
  a: number;
}

/** Rayon de la case dans la boîte 100 × 100 de l'emblème, et demi-axes d'une graine. */
export const R_CASE = 34;
export const GRAINE_RX = 11;
export const GRAINE_RY = 8;

/**
 * Position des graines dans la case : une au centre, puis en couronne. Les graines ne se touchent
 * pas et restent dans la case.
 */
export function graines(n: number): Graine[] {
  const k = Math.max(1, Math.min(6, Math.round(n)));
  if (k === 1) return [{ x: 50, y: 50, a: -20 }];
  const rayon = k === 2 ? 12 : k === 3 ? 13 : k === 4 ? 16 : k === 5 ? 19 : 22;
  const out: Graine[] = [];
  for (let i = 0; i < k; i++) {
    const t = -Math.PI / 2 + (i * Math.PI * 2) / k;
    out.push({ x: round(50 + Math.cos(t) * rayon), y: round(50 + Math.sin(t) * rayon), a: Math.round((t * 180) / Math.PI + 90) });
  }
  return out;
}

const round = (v: number) => Math.round(v * 100) / 100;

/** Teintes des graines, comme sur le plateau : or, cuivre, bronze, étain. */
const TEINTES = ['#e9c25a', '#c9783a', '#9a5a2c', '#8f8f8a'] as const;

/** Emblème d'un niveau, en SVG autonome (identifiants préfixés par le niveau pour éviter les collisions). */
export function emblemeSvg(id: number): string {
  const n = Math.max(1, Math.min(6, Math.round(id)));
  const acc = accentNiveau(n);
  const p = `emb${n}`;
  const seeds = graines(n)
    .map((g, i) => {
      const c = TEINTES[i % TEINTES.length];
      return `<g transform="translate(${g.x} ${g.y}) rotate(${g.a})"><ellipse rx="${GRAINE_RX}" ry="${GRAINE_RY}" fill="${c}"/><ellipse rx="${GRAINE_RX}" ry="${GRAINE_RY}" fill="url(#${p}l)"/></g>`;
    })
    .join('');
  return (
    `<svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true" data-graines="${n}">` +
    `<defs><radialGradient id="${p}c" cx="50%" cy="40%" r="60%"><stop offset="0" stop-color="#5a3018"/><stop offset="1" stop-color="#1c0d05"/></radialGradient>` +
    `<radialGradient id="${p}l" cx="35%" cy="30%" r="70%"><stop offset="0" stop-color="#fff6d8" stop-opacity="0.85"/><stop offset="0.45" stop-color="#fff6d8" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity="0.35"/></radialGradient></defs>` +
    `<circle cx="50" cy="50" r="47" fill="${acc}"/>` +
    `<circle cx="50" cy="50" r="47" fill="none" stroke="#f2ecdc" stroke-width="2.5" stroke-dasharray="5 4" opacity="0.7"/>` +
    `<circle cx="50" cy="50" r="${R_CASE + 4}" fill="#2a160a"/>` +
    `<circle cx="50" cy="50" r="${R_CASE}" fill="url(#${p}c)"/>` +
    seeds +
    `</svg>`
  );
}

/** Texte du bouton principal : il nomme l'adversaire choisi. */
export function titreJouer(nom: string): string {
  return `Jouer contre ${nom}`;
}

/** Bilan contre un niveau (« 3 victoires · 1 défaite »), ou chaîne vide si jamais joué. */
export function bilanCourt(t: { wins: number; losses: number; draws?: number } | undefined): string {
  if (!t || t.wins + t.losses + (t.draws ?? 0) === 0) return '';
  const pl = (n: number, mot: string) => `${n} ${mot}${n > 1 ? 's' : ''}`;
  const parts = [pl(t.wins, 'victoire'), pl(t.losses, 'défaite')];
  if (t.draws) parts.push(pl(t.draws, 'nulle'));
  return parts.join(' · ');
}
