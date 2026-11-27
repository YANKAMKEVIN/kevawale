import { describe, expect, it } from 'vitest';
import { BACKUP_KEY, defaultSave, encode, loadSave, MemoryStore, migrate, SAVE_KEY, sanitize, writeSave } from '../../src/save/store';
import { SAVE_VERSION } from '../../src/save/schema';
import { fnv1a } from '../../src/core/rng';

describe('sauvegarde', () => {
  it('neuve quand rien n’est stocké', () => {
    const r = loadSave(new MemoryStore());
    expect(r.source).toBe('neuve');
    expect(r.data).toEqual(defaultSave());
  });

  it('aller-retour fidèle', () => {
    const store = new MemoryStore();
    const d = defaultSave();
    d.campaign.ngo = { stars: [true, false, true], wins: 2, losses: 1, best: 9 };
    d.quick['4'] = { wins: 3, losses: 2, draws: 1 };
    d.settings.speed = 'vive';
    d.current = { mode: 'rapide', masterId: null, level: 4, starter: 1, moves: [7, 2, 9], usedAssist: true };
    expect(writeSave(store, d)).toBe(true);
    const r = loadSave(store);
    expect(r.source).toBe('principale');
    expect(r.data.campaign.ngo).toEqual(d.campaign.ngo);
    expect(r.data.quick['4']).toEqual(d.quick['4']);
    expect(r.data.current).toEqual(d.current);
    expect(r.data.settings.speed).toBe('vive');
  });

  it('bascule sur la copie de secours si la principale est corrompue', () => {
    const store = new MemoryStore();
    const d = defaultSave();
    d.duo = 5;
    writeSave(store, d);
    d.duo = 6;
    writeSave(store, d); // la v5 devient la copie de secours
    store.setItem(SAVE_KEY, store.getItem(SAVE_KEY)!.replace('"duo\\":6', '"duo\\":7')); // somme fausse
    const r = loadSave(store);
    expect(r.source).toBe('secours');
    expect(r.data.duo).toBe(5);
  });

  it('JSON illisible : partie neuve, sans planter', () => {
    const store = new MemoryStore();
    store.setItem(SAVE_KEY, '{oups');
    store.setItem(BACKUP_KEY, 'null');
    expect(loadSave(store).source).toBe('neuve');
  });

  it('refuse une sauvegarde plus récente que le jeu', () => {
    expect(() => migrate({ version: SAVE_VERSION + 1 })).toThrow();
    const store = new MemoryStore();
    const json = JSON.stringify({ version: SAVE_VERSION + 1 });
    store.setItem(SAVE_KEY, JSON.stringify({ sum: fnv1a(json), data: json }));
    expect(loadSave(store).source).toBe('neuve');
  });

  it('migre une sauvegarde v1', () => {
    const v1 = { version: 1, stars: { ngo: 2, ekane: 3, inconnu: 3 }, sound: false, levelWins: { '2': 4 } };
    const store = new MemoryStore();
    const json = JSON.stringify(v1);
    store.setItem(SAVE_KEY, JSON.stringify({ sum: fnv1a(json), data: json }));
    const r = loadSave(store);
    expect(r.data.version).toBe(SAVE_VERSION);
    expect(r.data.campaign.ngo?.stars).toEqual([true, true, false]);
    expect(r.data.campaign.ekane?.wins).toBe(1);
    expect(r.data.campaign.inconnu).toBeUndefined();
    expect(r.data.settings.music).toBe(0);
    expect(r.data.quick['2']?.wins).toBe(4);
  });

  it('nettoie les champs aberrants', () => {
    const d = sanitize({
      version: SAVE_VERSION,
      campaign: { ngo: { stars: ['oui', true], wins: -4, best: 400 }, faux: { wins: 1 } },
      quick: { '3': { wins: 'beaucoup' }, '99': { wins: 1 } },
      settings: { music: 7, sfx: -1, speed: 'turbo', haptics: 'non' },
      current: { mode: 'campagne', masterId: 'personne', moves: [1] },
      duo: Infinity,
    });
    expect(d.campaign.ngo).toEqual({ stars: [false, true, false], wins: 0, losses: 0, best: 48 });
    expect(d.campaign.faux).toBeUndefined();
    expect(d.quick['3']).toEqual({ wins: 0, losses: 0, draws: 0 });
    expect(d.quick['99']).toBeUndefined();
    expect(d.settings).toEqual({ music: 1, sfx: 0, haptics: true, speed: 'normale', preview: true });
    expect(d.current).toBeNull();
    expect(d.duo).toBe(0);
  });

  it('rejette une partie en cours aux coups invalides', () => {
    const d = sanitize({ version: SAVE_VERSION, current: { mode: 'rapide', moves: [1, 15] } });
    expect(d.current).toBeNull();
  });

  it('écriture impossible (quota) : renvoie faux sans lever', () => {
    const store = new MemoryStore();
    store.setItem = () => {
      throw new Error('quota');
    };
    expect(writeSave(store, defaultSave())).toBe(false);
  });

  it('enveloppe avec somme de contrôle', () => {
    const env = JSON.parse(encode(defaultSave())) as { sum: string; data: string };
    expect(env.sum).toBe(fnv1a(env.data));
  });
});
