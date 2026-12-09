import { expect, test } from '@playwright/test';
import { expectScreen, playOut, savedData, snap } from './helpers';

test.beforeEach(async ({ page }) => {
  page.on('pageerror', (e) => {
    throw e;
  });
});

test('menus, règles, réglages persistants', async ({ page }) => {
  await page.goto('./?rapide');
  await expectScreen(page, 'titre');
  await expect(page.locator('h1')).toHaveText('Kevawalé');
  await page.click('[data-action=regles]');
  await expectScreen(page, 'regles');
  await expect(page.locator('.rule')).toHaveCount(7);
  await page.click('[data-action=retour]');
  await page.click('[data-action=reglages]');
  await page.click('[data-setting=preview]');
  await page.click('text=Vive');
  await page.click('[data-action=retour]');
  await page.reload();
  const s = (await savedData(page)) as { settings: { preview: boolean; speed: string } };
  expect(s.settings.preview).toBe(false);
  expect(s.settings.speed).toBe('vive');
});

test('premier lancement : « Jouer » mène au premier Maître en un seul toucher', async ({ page }) => {
  await page.goto('./?rapide');
  await expectScreen(page, 'titre');
  await expect(page.locator('.title-screen .btn.primary')).toHaveCount(1);
  await page.click('[data-action=premiere-partie]');
  await expectScreen(page, 'jeu');
  const s = (await savedData(page)) as { current: { mode: string; masterId: string } };
  expect(s.current.mode).toBe('campagne');
  expect(s.current.masterId).toBe('ngo');
  // Une fois la partie lancée, l'accueil propose de la reprendre : plus de raccourci.
  await page.reload();
  await expectScreen(page, 'titre');
  await expect(page.locator('[data-action=premiere-partie]')).toHaveCount(0);
  await expect(page.locator('[data-action=reprendre]')).toBeVisible();
});

test('partie rapide complète, bilan enregistré, rejouer', async ({ page }) => {
  await page.goto('./?rapide&capia=1');
  await page.click('[data-action=rapide]');
  await expectScreen(page, 'rapide');
  await page.click('[data-level="1"]');
  await page.click('[data-action=jouer]');
  await expectScreen(page, 'jeu');
  await playOut(page);
  await expectScreen(page, 'resultat');
  // Fin de partie mise en scène : médaillon de l'adversaire et scores nommés.
  await expect(page.locator('[data-screen=resultat] .medal')).toBeVisible();
  await expect(page.locator('[data-screen=resultat] .score-col span')).toHaveText(['Toi', 'Novice']);
  const s = (await savedData(page)) as { quick: Record<string, { wins: number; losses: number; draws: number }>; current: unknown };
  const t = s.quick['1']!;
  expect(t.wins + t.losses + t.draws).toBe(1);
  expect(s.current).toBeNull();
  await page.click('[data-action=rejouer]');
  await expectScreen(page, 'jeu');
  expect((await snap(page))?.state.ply).toBe(0);
});

test('une partie interrompue reprend à l’identique', async ({ page }) => {
  await page.goto('./?rapide&capia=1');
  await page.click('[data-action=rapide]');
  await page.click('[data-action=jouer]');
  await page.waitForFunction(() => (window as unknown as { __kevawale: { game: () => { legal: number[] } | null } }).__kevawale.game()?.legal.length);
  for (let k = 0; k < 3; k++) {
    const g = (await snap(page))!;
    const c = g.pits[g.legal[0]!]!;
    await page.mouse.click(c.x, c.y);
    await page.waitForFunction((ply) => {
      const s = (window as unknown as { __kevawale: { game: () => { state: { ply: number }; legal: number[]; busy: boolean } | null } }).__kevawale.game();
      return s && s.state.ply >= ply + 2 && s.legal.length > 0 && !s.busy;
    }, g.state.ply);
  }
  const before = (await snap(page))!.state;
  await page.reload();
  await page.click('[data-action=reprendre]');
  await expectScreen(page, 'jeu');
  expect((await snap(page))!.state).toEqual(before);
});

test('annuler et conseil', async ({ page }) => {
  await page.goto('./?rapide&capia=1');
  await page.click('[data-action=rapide]');
  await page.click('[data-action=jouer]');
  await page.waitForFunction(() => (window as unknown as { __kevawale: { game: () => { legal: number[] } | null } }).__kevawale.game()?.legal.length);
  await expect(page.getByLabel('Annuler le dernier coup')).toBeDisabled();
  const g = (await snap(page))!;
  await page.mouse.click(g.pits[2]!.x, g.pits[2]!.y);
  await page.waitForFunction(() => {
    const s = (window as unknown as { __kevawale: { game: () => { state: { ply: number }; legal: number[]; busy: boolean } | null } }).__kevawale.game();
    return s && s.state.ply === 2 && !s.busy;
  });
  await page.getByLabel('Annuler le dernier coup').click();
  expect((await snap(page))!.state.ply).toBe(0);
  await page.getByLabel('Conseil').click();
  await expect(page.getByLabel('Conseil')).toBeEnabled();
});

test('deux joueurs sur le même appareil', async ({ page }) => {
  await page.goto('./?rapide');
  await page.click('[data-action=duo]');
  for (let k = 0; k < 6; k++) {
    const g = (await snap(page))!;
    expect(g.human).toBe(true);
    const c = g.pits[g.legal[g.legal.length - 1]!]!;
    await page.mouse.click(c.x, c.y);
    await page.waitForFunction((ply) => (window as unknown as { __kevawale: { game: () => { state: { ply: number }; busy: boolean } | null } }).__kevawale.game()?.state.ply === ply + 1, g.state.ply);
    await page.waitForFunction(() => !(window as unknown as { __kevawale: { game: () => { busy: boolean } | null } }).__kevawale.game()?.busy);
  }
  await page.getByLabel('Menu').click();
  await page.click('[data-action=quitter]');
  await expectScreen(page, 'titre');
  await expect(page.locator('[data-action=reprendre]')).toBeVisible();
});

test('abandon en campagne : défaite comptée', async ({ page }) => {
  await page.goto('./?rapide&capia=1');
  await page.click('[data-action=campagne]');
  await page.click('[data-master=ngo]');
  await page.click('[data-action=defier]');
  await expectScreen(page, 'jeu');
  await page.getByLabel('Menu').click();
  await page.click('[data-action=abandonner]');
  await expectScreen(page, 'resultat');
  await expect(page.locator('.dialog h2')).toHaveText('Défaite');
  const s = (await savedData(page)) as { campaign: Record<string, { losses: number }> };
  expect(s.campaign.ngo?.losses).toBe(1);
});

test('ouverture : duel, graines versées des greniers, main fantôme au tout premier coup', async ({ page }) => {
  // Sans « ?rapide » : on veut voir la vraie mise en scène.
  await page.goto('./');
  await expectScreen(page, 'titre');
  await page.click('[data-action=premiere-partie]');
  await expectScreen(page, 'jeu');
  // Le bandeau de duel présente Mama Ngo face au joueur, sans bloquer la main.
  const duel = page.locator('[data-duel]');
  await expect(duel).toBeVisible();
  await expect(duel).toContainText('Mama Ngo');
  await expect(duel).toHaveCSS('pointer-events', 'none');
  // Pendant la distribution, on ne peut pas jouer.
  expect((await snap(page))?.busy).toBe(true);
  await expect(page.locator('.game')).toHaveAttribute('data-mise-en-place', 'faite', { timeout: 10_000 });
  await expect(duel).toHaveCount(0, { timeout: 5_000 });
  const g = await snap(page);
  expect(g?.state.pits).toEqual(Array(12).fill(4));
  // Main fantôme posée sur une case jouable.
  const hand = page.locator('.ghost-hand');
  await expect(hand).toBeVisible();
  const box = (await hand.boundingBox())!;
  const tip = { x: box.x + box.width / 2, y: box.y };
  const pit = g!.legal.find((p) => Math.hypot(g!.pits[p]!.x - tip.x, g!.pits[p]!.y - tip.y) < g!.pits[p]!.r);
  expect(pit).toBeDefined();
  // Un toucher sur la case montrée joue le coup et efface la main.
  await page.mouse.click(g!.pits[pit!]!.x, g!.pits[pit!]!.y);
  await expect(hand).toHaveCount(0);
  await page.waitForFunction(() => (window as unknown as { __kevawale: { game: () => { state: { ply: number } } | null } }).__kevawale.game()?.state.ply !== 0);
});
