import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { buildFixtures, serialize } from '../../natif/outils/fixtures';

/**
 * Les versions natives (Kotlin, Swift) se testent contre natif/spec/*.json.
 * Si les règles, l'IA, la sauvegarde ou la campagne web changent, ce test échoue tant que
 * les fixtures n'ont pas été régénérées (npm run natif:fixtures) : la CI native suit alors.
 */
describe('fixtures de conformité des versions natives', () => {
  const built = buildFixtures();
  for (const [name, data] of Object.entries(built)) {
    it(`natif/spec/${name}.json est à jour`, () => {
      const onDisk = readFileSync(new URL(`../../natif/spec/${name}.json`, import.meta.url), 'utf8');
      expect(onDisk === serialize(data)).toBe(true);
    });
  }
  it('couvre des parties complètes, des grands chelems et des famines', () => {
    const r = built.regles as { games: { steps: { grandSlam: boolean; outcome: { reason: string } | null }[] }[] };
    const steps = r.games.flatMap((g) => g.steps);
    expect(steps.length).toBeGreaterThan(1500);
    expect(steps.some((s) => s.grandSlam)).toBe(true);
    expect(steps.filter((s) => s.outcome).length).toBe(r.games.length);
  });
});
