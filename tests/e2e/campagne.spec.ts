import { expect, test } from '@playwright/test';
import { MASTERS } from '../../src/campaign/masters';
import { expectScreen, playOut, savedData } from './helpers';

test('la Route des Maîtres jouée de bout en bout dans le vrai jeu', async ({ page }) => {
  test.setTimeout(600_000);
  page.on('pageerror', (e) => {
    throw e;
  });
  await page.goto('./?rapide&capia=1');
  await page.click('[data-action=campagne]');
  await expect(page.locator('[data-master].locked')).toHaveCount(7);
  await page.click('[data-master=ngo]');
  for (const m of MASTERS) {
    await expectScreen(page, 'maitre');
    await expect(page.locator('.intro h2')).toHaveText(m.name);
    await page.click('[data-action=defier]');
    let won = false;
    for (let attempt = 0; attempt < 4 && !won; attempt++) {
      await playOut(page);
      won = (await page.locator('[data-screen=resultat]').getAttribute('data-winner')) === '0';
      if (!won) await page.click('[data-action=rejouer]');
    }
    expect(won, `victoire contre ${m.name}`).toBe(true);
    await page.click('[data-action=suivant]');
  }
  await expectScreen(page, 'fin');
  const s = (await savedData(page)) as { campaign: Record<string, { wins: number }>; endingSeen: boolean };
  expect(MASTERS.every((m) => (s.campaign[m.id]?.wins ?? 0) >= 1)).toBe(true);
  expect(s.endingSeen).toBe(true);
  await page.reload();
  await page.click('[data-action=campagne]');
  await expect(page.locator('[data-master].locked')).toHaveCount(0);
  await expect(page.locator('.page-head .sub')).toContainText('/ 24 étoiles');
});
