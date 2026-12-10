import { expect, test } from '@playwright/test';
import { expectScreen } from './helpers';

test.beforeEach(async ({ page }) => {
  page.on('pageerror', (e) => {
    throw e;
  });
});

test('partie rapide : un emblème par adversaire, « Jouer » visible sans défiler', async ({ page }) => {
  await page.goto('./?rapide');
  await page.click('[data-action=rapide]');
  await expectScreen(page, 'rapide');
  // Six emblèmes, autant de graines que le niveau.
  const emblemes = page.locator('[data-screen=rapide] .card.adversaire svg');
  await expect(emblemes).toHaveCount(6);
  for (let n = 1; n <= 6; n++) await expect(page.locator(`[data-level="${n}"] svg`)).toHaveAttribute('data-graines', String(n));
  // Le bouton principal est dans l'écran dès l'arrivée, et nomme l'adversaire choisi.
  const jouer = page.locator('[data-action=jouer]');
  await expect(jouer).toBeInViewport({ ratio: 1 });
  await expect(jouer).toHaveText('Jouer contre Habitué');
  const box = await jouer.boundingBox();
  expect(box!.height).toBeGreaterThanOrEqual(52);
  await page.click('[data-level="5"]');
  await expect(jouer).toHaveText('Jouer contre Maître');
  await expect(page.locator('[data-level="5"]')).toHaveAttribute('aria-pressed', 'true');
  await expect(page.locator('.rapide-blurb')).toContainText('Lit la partie');
  await expect(jouer).toBeInViewport({ ratio: 1 });
  // En jeu, l'emblème du niveau remplace l'initiale de l'adversaire.
  await jouer.click();
  await expectScreen(page, 'jeu');
  await expect(page.locator('.player-card[data-side="1"] [data-embleme="5"] svg')).toBeVisible();
});
