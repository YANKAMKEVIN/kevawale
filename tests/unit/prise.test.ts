import { describe, expect, it } from 'vitest';
import { BOND_MS, ENVOL_MS, ONDE_MS, SECOUSSE_MS, ampleur, bond, envol, onde, secousse, titrePrise } from '../../src/render/prise';

describe('la prise', () => {
  it('nomme la prise selon le nombre de cases et de graines', () => {
    expect(titrePrise({ cases: 1, graines: 2 })).toBe('Prise !');
    expect(titrePrise({ cases: 2, graines: 5 })).toBe('Double prise !');
    expect(titrePrise({ cases: 3, graines: 7 })).toBe('Triple prise !');
    expect(titrePrise({ cases: 4, graines: 9 })).toBe('Razzia !');
    // Une seule case très chargée compte comme une razzia.
    expect(titrePrise({ cases: 1, graines: 12 })).toBe('Razzia !');
  });

  it("l'ampleur monte avec la prise, de 1 à 4", () => {
    expect(ampleur({ cases: 1, graines: 2 })).toBe(1);
    expect(ampleur({ cases: 1, graines: 4 })).toBe(2);
    expect(ampleur({ cases: 2, graines: 4 })).toBe(2);
    expect(ampleur({ cases: 3, graines: 6 })).toBe(3);
    expect(ampleur({ cases: 5, graines: 13 })).toBe(4);
  });

  it("l'onde s'élargit et s'efface, plus large pour une grosse prise", () => {
    const debut = onde(0, 1);
    const fin = onde(ONDE_MS, 1);
    expect(debut.rayon).toBe(1);
    expect(debut.alpha).toBeGreaterThan(0.8);
    expect(fin.alpha).toBe(0);
    expect(onde(ONDE_MS, 4).rayon).toBeGreaterThan(fin.rayon);
  });

  it('la secousse ne touche que les grosses prises et retombe à zéro', () => {
    expect(secousse(40, 1)).toEqual({ x: 0, y: 0 });
    expect(secousse(40, 2)).toEqual({ x: 0, y: 0 });
    const s3 = secousse(40, 3);
    const s4 = secousse(40, 4);
    expect(Math.abs(s3.x) + Math.abs(s3.y)).toBeGreaterThan(0);
    expect(Math.hypot(s4.x, s4.y)).toBeGreaterThan(Math.hypot(s3.x, s3.y));
    expect(secousse(SECOUSSE_MS, 4)).toEqual({ x: 0, y: 0 });
    for (let t = 0; t < SECOUSSE_MS; t += 7) expect(Math.hypot(secousse(t, 4).x, secousse(t, 4).y)).toBeLessThanOrEqual(7);
  });

  it('le médaillon du grenier bondit puis revient à sa taille', () => {
    expect(bond(-5)).toBe(1);
    expect(bond(BOND_MS / 2)).toBeGreaterThan(1.2);
    expect(bond(BOND_MS)).toBe(1);
  });

  it('le « +N » surgit, monte et disparaît', () => {
    const a = envol(0);
    const b = envol(ENVOL_MS * 0.2);
    const c = envol(ENVOL_MS);
    expect(a.k).toBe(0);
    expect(b.echelle).toBeGreaterThan(a.echelle);
    expect(b.alpha).toBe(1);
    expect(c.k).toBe(1);
    expect(c.alpha).toBe(0);
  });
});
