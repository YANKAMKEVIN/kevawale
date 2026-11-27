import { expect } from '@playwright/test';
import type { Page } from '@playwright/test';
import { search } from '../../src/ai/search';
import type { GameState } from '../../src/core/rules';

interface Snapshot {
  state: GameState;
  legal: number[];
  human: boolean;
  outcome: { winner: 0 | 1 | null } | null;
  pits: { x: number; y: number; r: number }[];
  busy: boolean;
}

export const snap = (page: Page): Promise<Snapshot | null> =>
  page.evaluate(() => (window as unknown as { __kevawale: { game: () => Snapshot | null } }).__kevawale.game());

/** Joue la partie en cours jusqu'au bout en touchant réellement les cases du plateau. */
export async function playOut(page: Page, choose: 'fort' | 'premier' = 'fort', maxMoves = 400): Promise<void> {
  for (let i = 0; i < maxMoves; i++) {
    if (await page.locator('[data-screen=resultat]').isVisible()) return;
    const handle = await page.waitForFunction(
      () => {
        const g = (window as unknown as { __kevawale: { game: () => Snapshot | null } }).__kevawale.game();
        const res = document.querySelector('[data-screen=resultat]');
        return res ? 'fin' : g && g.legal.length > 0 && !g.busy ? 'jouer' : null;
      },
      null,
      { timeout: 30_000 },
    );
    if ((await handle.jsonValue()) === 'fin') return;
    const g = await snap(page);
    if (!g) throw new Error('pas de partie');
    const pit = choose === 'fort' ? search(g.state, { depth: 6, timeMs: 0, noise: 0, blunder: 0, hoard: 0.5, pressure: 0.7 }).move : (g.legal[0] as number);
    const c = g.pits[pit]!;
    await page.mouse.click(c.x, c.y);
    await page.waitForFunction((ply) => {
      const s = (window as unknown as { __kevawale: { game: () => Snapshot | null } }).__kevawale.game();
      return !s || s.state.ply !== ply || document.querySelector('[data-screen=resultat]');
    }, g.state.ply);
  }
  throw new Error('partie trop longue');
}

export async function savedData(page: Page): Promise<Record<string, unknown>> {
  return page.evaluate(() => (window as unknown as { __kevawale: { save: () => Record<string, unknown> } }).__kevawale.save());
}

export async function expectScreen(page: Page, name: string): Promise<void> {
  await expect(page.locator(`[data-screen=${name}]`).first()).toBeVisible();
}
