import { expect, test } from '@playwright/test';
import { expectScreen, snap } from './helpers';
import { search } from '../../src/ai/search';
import { play } from '../../src/core/rules';

test.beforeEach(async ({ page }) => {
  page.on('pageerror', (e) => {
    throw e;
  });
});

interface Partie {
  legal: number[];
  busy: boolean;
}

test('la prise : bandeau qui la nomme, « +N », sans bloquer la main', async ({ page }) => {
  // Sans « ?rapide » : on veut voir la vraie mise en scène.
  await page.goto('./');
  await page.click('[data-action=rapide]');
  await page.click('[data-level="1"]');
  await page.click('[data-action=jouer]');
  await expectScreen(page, 'jeu');
  for (let i = 0; i < 80; i++) {
    await page.waitForFunction(
      () => {
        const g = (window as unknown as { __kevawale: { game: () => Partie | null } }).__kevawale.game();
        return g && g.legal.length > 0 && !g.busy;
      },
      null,
      { timeout: 30_000 },
    );
    const g = (await snap(page))!;
    const coup = search(g.state, { depth: 6, timeMs: 0, noise: 0, blunder: 0, hoard: 0.5, pressure: 0.7 }).move;
    const r = play(g.state, coup);
    const gain = r.captures.reduce((a, c) => a + c.seeds, 0);
    const c = g.pits[coup]!;
    await page.mouse.click(c.x, c.y);
    if (gain === 0 || r.grandSlam) continue;
    const bandeau = page.locator('.prise');
    await expect(bandeau).toBeVisible({ timeout: 8_000 });
    await expect(bandeau).toHaveClass(/moi/);
    await expect(bandeau.locator('.titre')).toHaveText(/^(Prise|Double prise|Triple prise|Razzia) !$/);
    await expect(bandeau.locator('.gain')).toHaveText(`+${gain}`);
    await expect(bandeau).toHaveCSS('pointer-events', 'none');
    await expect(page.locator('.game')).toHaveAttribute('data-prise', /prise|Razzia/i);
    // Le bandeau s'efface tout seul et la partie continue.
    await expect(bandeau).toHaveCount(0, { timeout: 4_000 });
    return;
  }
  throw new Error('aucune prise en 80 coups');
});
