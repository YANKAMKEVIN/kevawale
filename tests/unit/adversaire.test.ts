import { describe, expect, it } from 'vitest';
import { ACCENTS, GRAINE_RX, R_CASE, accentNiveau, bilanCourt, emblemeSvg, graines, titreJouer } from '../../src/ui/adversaire';

describe('visages des adversaires de partie rapide', () => {
  it('met autant de graines que le niveau, de 1 à 6', () => {
    for (let n = 1; n <= 6; n++) expect(graines(n)).toHaveLength(n);
    expect(graines(0)).toHaveLength(1);
    expect(graines(9)).toHaveLength(6);
  });

  it('les graines restent dans la case et ne se touchent pas', () => {
    for (let n = 1; n <= 6; n++) {
      const g = graines(n);
      for (const a of g) expect(Math.hypot(a.x - 50, a.y - 50) + GRAINE_RX).toBeLessThanOrEqual(R_CASE);
      for (let i = 0; i < g.length; i++)
        for (let j = i + 1; j < g.length; j++) expect(Math.hypot(g[i]!.x - g[j]!.x, g[i]!.y - g[j]!.y)).toBeGreaterThanOrEqual(2 * GRAINE_RX - 0.01);
    }
  });

  it('donne une couleur distincte à chaque niveau, bornée aux six niveaux', () => {
    expect(new Set(ACCENTS).size).toBe(6);
    expect(accentNiveau(1)).toBe(ACCENTS[0]);
    expect(accentNiveau(6)).toBe(ACCENTS[5]);
    expect(accentNiveau(0)).toBe(ACCENTS[0]);
    expect(accentNiveau(42)).toBe(ACCENTS[5]);
  });

  it('dessine un SVG autonome, aux identifiants propres à chaque niveau', () => {
    const a = emblemeSvg(2);
    const b = emblemeSvg(5);
    expect(a.startsWith('<svg')).toBe(true);
    expect(a).toContain('data-graines="2"');
    expect((b.match(/<ellipse/g) ?? []).length).toBe(10);
    expect(a).toContain('id="emb2c"');
    expect(b).not.toContain('emb2');
    expect(b).toContain(accentNiveau(5));
  });

  it('nomme l’adversaire sur le bouton principal', () => {
    expect(titreJouer('Habitué')).toBe('Jouer contre Habitué');
  });

  it('résume le bilan en court, rien si jamais joué', () => {
    expect(bilanCourt(undefined)).toBe('');
    expect(bilanCourt({ wins: 0, losses: 0, draws: 0 })).toBe('');
    expect(bilanCourt({ wins: 3, losses: 1 })).toBe('3 victoires · 1 défaite');
    expect(bilanCourt({ wins: 1, losses: 0, draws: 2 })).toBe('1 victoire · 0 défaite · 2 nulles');
  });
});
