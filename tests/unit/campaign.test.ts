import { describe, expect, it } from 'vitest';
import { goalMet, goalText, isUnlocked, MASTERS, starsFor } from '../../src/campaign/masters';
import type { GameReport } from '../../src/campaign/masters';
import { campaignComplete, isNewcomer, recordCampaign, recordQuick, totalStars, unlockedMasters } from '../../src/campaign/progress';
import { defaultSave } from '../../src/save/store';
import { Session } from '../../src/game/session';
import { search } from '../../src/ai/search';
import { legalMoves } from '../../src/core/rules';

const win = (my: number, their: number, extra: Partial<GameReport> = {}): GameReport => ({ won: true, myScore: my, theirScore: their, plies: 80, usedAssist: false, ...extra });

describe('Maîtres', () => {
  it('huit Maîtres, de plus en plus forts', () => {
    expect(MASTERS).toHaveLength(8);
    expect(new Set(MASTERS.map((m) => m.id)).size).toBe(8);
    for (let i = 1; i < MASTERS.length; i++) {
      expect(MASTERS[i]!.profile.depth).toBeGreaterThanOrEqual(MASTERS[i - 1]!.profile.depth);
      expect(MASTERS[i]!.index).toBe(i + 1);
    }
    for (const m of MASTERS) {
      expect(m.intro.length).toBeGreaterThan(20);
      expect(m.stars[0]).toEqual({ kind: 'win' });
      for (const g of m.stars) expect(goalText(g).length).toBeGreaterThan(5);
    }
  });

  it('objectifs d’étoiles', () => {
    expect(goalMet({ kind: 'win' }, { ...win(25, 10), won: false })).toBe(false);
    expect(goalMet({ kind: 'margin', min: 8 }, win(28, 20))).toBe(true);
    expect(goalMet({ kind: 'margin', min: 8 }, win(27, 21))).toBe(false);
    expect(goalMet({ kind: 'pure' }, win(25, 20, { usedAssist: true }))).toBe(false);
    expect(goalMet({ kind: 'fast', maxPlies: 70 }, win(25, 20, { plies: 70 }))).toBe(true);
    expect(goalMet({ kind: 'clean', maxConceded: 12 }, win(30, 13))).toBe(false);
    expect(starsFor(MASTERS[0]!, win(30, 10))).toEqual([true, true, true]);
  });

  it('déblocage progressif', () => {
    expect(isUnlocked(1, new Set())).toBe(true);
    expect(isUnlocked(2, new Set())).toBe(false);
    expect(isUnlocked(2, new Set(['ngo']))).toBe(true);
  });
});

describe('progression', () => {
  it('premier lancement : nouveau venu tant qu’aucune partie n’est jouée ni en cours', () => {
    const fresh = defaultSave();
    expect(isNewcomer(fresh)).toBe(true);
    const played = defaultSave();
    recordQuick(played, 1, 0);
    expect(isNewcomer(played)).toBe(false);
    const master = defaultSave();
    recordCampaign(master, 'ngo', { ...win(20, 26), won: false });
    expect(isNewcomer(master)).toBe(false);
    const inGame = defaultSave();
    inGame.current = new Session({ mode: 'duo', starter: 0 }).toSaved();
    expect(isNewcomer(inGame)).toBe(false);
  });

  it('une victoire débloque le Maître suivant et cumule les étoiles', () => {
    const save = defaultSave();
    expect(unlockedMasters(save).map((m) => m.id)).toEqual(['ngo']);
    const lose = recordCampaign(save, 'ngo', { ...win(20, 26), won: false });
    expect(lose.unlocked).toBeNull();
    expect(save.campaign.ngo?.losses).toBe(1);
    const u = recordCampaign(save, 'ngo', win(26, 20, { usedAssist: true }));
    expect(u.firstWin).toBe(true);
    expect(u.unlocked?.id).toBe('ekane');
    expect(u.stars).toEqual([true, false, false]);
    const u2 = recordCampaign(save, 'ngo', win(30, 10));
    expect(u2.newStars).toEqual([false, true, true]);
    expect(u2.unlocked).toBeNull();
    expect(totalStars(save)).toBe(3);
  });

  it('campagne terminée après le Grand Maître', () => {
    const save = defaultSave();
    let last = null;
    for (const m of MASTERS) last = recordCampaign(save, m.id, win(25, 23));
    expect(last?.completed).toBe(true);
    expect(campaignComplete(save)).toBe(true);
    expect(() => recordCampaign(save, 'inconnu', win(25, 1))).toThrow();
  });

  it('partie rapide : bilan par niveau', () => {
    const save = defaultSave();
    recordQuick(save, 3, 0);
    recordQuick(save, 3, 1);
    recordQuick(save, 3, null);
    expect(save.quick['3']).toEqual({ wins: 1, losses: 1, draws: 1 });
  });
});

describe('session', () => {
  it('joue, annule jusqu’au dernier tour humain, reconstruit depuis la sauvegarde', () => {
    const s = new Session({ mode: 'rapide', level: 2, starter: 0 });
    expect(s.isHumanTurn()).toBe(true);
    s.apply(2);
    expect(s.isHumanTurn()).toBe(false);
    s.apply(search(s.state, MASTERS[0]!.profile, 1).move);
    expect(s.isHumanTurn()).toBe(true);
    expect(s.canUndo()).toBe(true);
    expect(s.undo()).toBe(true);
    expect(s.plies).toBe(0);
    expect(s.usedAssist).toBe(true);
    s.apply(3);
    const again = Session.fromSaved(s.toSaved());
    expect(again?.state).toEqual(s.state);
    expect(again?.usedAssist).toBe(true);
  });

  it('refuse une liste de coups illégale', () => {
    expect(Session.fromSaved({ mode: 'duo', masterId: null, level: 3, starter: 0, moves: [7], usedAssist: false })).toBeNull();
  });

  it('en duo, l’annulation revient d’un seul coup', () => {
    const s = new Session({ mode: 'duo', starter: 0 });
    s.apply(0);
    s.apply(6);
    expect(s.isHumanTurn()).toBe(true);
    s.undo();
    expect(s.plies).toBe(1);
  });

  it('abandon : défaite humaine', () => {
    const s = new Session({ mode: 'campagne', masterId: 'ngo', starter: 0 });
    expect(s.resign()).toEqual({ over: true, winner: 1, reason: 'abandon' });
    expect(s.canPlay(0)).toBe(false);
    expect(() => s.apply(0)).toThrow();
  });

  it('une partie complète se joue jusqu’au bout', () => {
    const s = new Session({ mode: 'rapide', level: 1, starter: 1 });
    let guard = 0;
    while (!s.outcome && guard++ < 500) s.apply(search(s.state, MASTERS[s.state.turn === 0 ? 2 : 0]!.profile, guard).move);
    expect(s.outcome).not.toBeNull();
    expect(legalMoves(s.state).length === 0 || s.outcome !== null).toBe(true);
    // Une partie terminée ne se recharge pas comme « en cours ».
    expect(Session.fromSaved(s.toSaved())).toBeNull();
  });
});
