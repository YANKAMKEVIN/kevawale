// @vitest-environment jsdom
import { describe, expect, it } from 'vitest';
import { LEVELS } from '../../src/ai/search';
import { MASTERS } from '../../src/campaign/masters';
import { recordCampaign, recordQuick } from '../../src/campaign/progress';
import { defaultSave } from '../../src/save/store';
import type { SavedGame } from '../../src/save/schema';
import { bandesTitre, etapeEnCours, titleScreen } from '../../src/ui/titre';
import type { TitleActions } from '../../src/ui/titre';

const victoire = { won: true, myScore: 25, theirScore: 10, plies: 80, usedAssist: false };
const partie: SavedGame = { mode: 'rapide', masterId: null, level: 3, starter: 0, moves: [], usedAssist: false };
const rien = (): void => undefined;
const actions = (plus: Partial<TitleActions> = {}): TitleActions => ({ resume: null, first: null, campaign: rien, quick: rien, duo: rien, rules: rien, settings: rien, ...plus });

describe('bandes de l’accueil', () => {
  it('premier lancement : « Semer » mène au premier Maître, une seule bande claire', () => {
    const b = bandesTitre(defaultSave());
    expect(b.map((x) => x.action)).toEqual(['premiere-partie', 'campagne', 'rapide', 'duo']);
    expect(b[0]).toMatchObject({ nom: 'Semer', principale: true });
    expect(b[0]!.note).toContain(MASTERS[0]!.name);
    expect(b.filter((x) => x.principale)).toHaveLength(1);
    expect(b[1]!.note).toBe(`Étape 1 sur ${MASTERS.length}`);
    expect(b[2]!.note).toBe(`${LEVELS.length} forces d’adversaire`);
  });

  it('partie en cours : « Reprendre » passe devant', () => {
    const s = defaultSave();
    s.current = partie;
    const b = bandesTitre(s);
    expect(b[0]).toMatchObject({ action: 'reprendre', nom: 'Reprendre', principale: true });
    expect(b.filter((x) => x.principale)).toHaveLength(1);
    expect(b.some((x) => x.action === 'premiere-partie')).toBe(false);
  });

  it('joueur revenu sans partie en cours : la Route devient « Semer » et nomme l’étape', () => {
    const s = defaultSave();
    recordCampaign(s, MASTERS[0]!.id, victoire);
    const b = bandesTitre(s);
    expect(b[0]).toMatchObject({ action: 'campagne', nom: 'Semer', principale: true });
    expect(b[0]!.note).toBe(`Route des Maîtres · étape 2, ${MASTERS[1]!.place}`);
    expect(etapeEnCours(s)).toMatchObject({ numero: 2, nom: MASTERS[1]!.name });
  });

  it('les étoiles gagnées s’affichent sur la bande de la Route', () => {
    const s = defaultSave();
    recordCampaign(s, MASTERS[0]!.id, victoire);
    s.current = partie;
    const route = bandesTitre(s).find((x) => x.action === 'campagne')!;
    expect(route.note).toMatch(/^Étape 2 sur 8 · [1-3] ★$/);
  });

  it('une partie rapide jouée ne fait plus de toi un nouveau venu', () => {
    const s = defaultSave();
    recordQuick(s, 1, 0);
    expect(bandesTitre(s).map((x) => x.action)).toEqual(['campagne', 'rapide', 'duo']);
  });

  it('Route terminée : l’étape reste la dernière', () => {
    const s = defaultSave();
    for (const m of MASTERS) recordCampaign(s, m.id, victoire);
    expect(etapeEnCours(s).numero).toBe(MASTERS.length);
  });
});

describe('écran d’accueil', () => {
  it('garde le tableau peint, les actions attendues et un seul bouton clair', () => {
    const el = titleScreen(actions({ first: rien }), '1.2.0', defaultSave());
    expect(el.querySelector('.title-art img')?.getAttribute('src')).toContain('titre.webp');
    expect(el.querySelector('h1')?.getAttribute('aria-label')).toBe('Kevawalé');
    expect([...el.querySelectorAll('[data-action]')].map((x) => x.getAttribute('data-action'))).toEqual(['premiere-partie', 'campagne', 'rapide', 'duo', 'regles', 'reglages']);
    expect(el.querySelectorAll('.btn.primary')).toHaveLength(1);
    expect(el.querySelector('[data-action=premiere-partie] .bande-nom')?.textContent).toBe('Semer');
  });

  it('chaque bande appelle son action', () => {
    const vus: string[] = [];
    const s = defaultSave();
    s.current = partie;
    const el = titleScreen(actions({ resume: () => vus.push('reprendre'), campaign: () => vus.push('campagne'), quick: () => vus.push('rapide'), duo: () => vus.push('duo'), rules: () => vus.push('regles'), settings: () => vus.push('reglages') }), '1.2.0', s);
    for (const b of el.querySelectorAll<HTMLElement>('[data-action]')) b.click();
    expect(vus).toEqual(['reprendre', 'campagne', 'rapide', 'duo', 'regles', 'reglages']);
  });
});
