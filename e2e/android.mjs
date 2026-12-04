/**
 * Parcours complet de l'appli Android de KEVAWALE sur un vrai Android (émulateur de la CI ou
 * téléphone branché en USB) : installation, démarrage, polices embarquées, pont natif, menus au
 * doigt, vraie partie contre l'IA en touchant les cases du plateau, bouton retour (menus, maître,
 * pause, reprise, titre), arrière-plan (partie enregistrée), paysage, cadence d'images, partie
 * gardée au titre, puis sortie de l'appli.
 *
 * Lancer : npm run mobile:test -- [chemin/vers/app.apk]
 * (APK de debug par défaut : il autorise l'inspection de la WebView par adb)
 */
import { spawn } from 'node:child_process';
import { createWriteStream, mkdirSync, readFileSync } from 'node:fs';
import { back, check, diag, finish, front, homeAndBack, inForeground, launch, measureFps, MIN_FPS, rotate, screenPoint, sh, shot, sleep, tapOn, until, VERSION } from './android-kit.mjs';

const APK = process.argv[2] || 'android/app/build/outputs/apk/debug/app-debug.apk';
const ecran = (page) => page.evaluate(() => document.getElementById('app').dataset.screen);
const partie = (page) => page.evaluate(() => window.__kevawale.game());
const enPause = (page) => page.evaluate(() => !!document.querySelector('[data-screen=pause]'));

/** Bouton retour, puis attente de l'état attendu. */
async function retourVers(page, libelle, fn, arg = null) {
  await back();
  if (await until(page, libelle, fn, 8000, arg)) check(true, libelle);
  else await diag(libelle);
}
const surEcran = (e) => document.getElementById('app').dataset.screen === e && !document.querySelector('[data-screen=pause], [data-screen=resultat]');

/** Remet l'appli au premier plan et referme la pause si elle s'est ouverte. */
async function enJeu(page) {
  await front();
  if (await enPause(page)) await tapOn(page, '[data-screen=pause] [data-action=continuer]');
}

/** Un coup au doigt : attend son tour, touche la première case jouable, attend que le coup parte. */
async function jouerUnCoup(page) {
  const pret = await page.waitForFunction(() => { const g = window.__kevawale.game(); return !!g && g.human && g.legal.length > 0 && !g.busy; }, null, { timeout: 60000 }).then(() => true, () => false);
  if (!pret) return false;
  const g = await partie(page);
  const c = g.pits[g.legal[0]];
  const p = await screenPoint(page, c.x, c.y);
  await sh(`input tap ${p.x} ${p.y}`);
  return page.waitForFunction((ply) => (window.__kevawale.game()?.state.ply ?? ply) !== ply, g.state.ply, { timeout: 8000 }).then(() => true, () => false);
}

// Journal d'Android en continu dans un fichier : il reste lisible même si l'émulateur s'arrête net.
mkdirSync('e2e/out', { recursive: true });
const journal = createWriteStream('e2e/out/logcat-continu.txt');
const logcat = spawn('adb', ['logcat', '-v', 'time'], { stdio: ['ignore', 'pipe', 'ignore'] });
logcat.stdout.pipe(journal);
const finJournal = () => {
  logcat.kill();
  const lignes = readFileSync('e2e/out/logcat-continu.txt', 'utf8').split('\n');
  const utiles = lignes.filter((l) => /chromium|WebView|renderer|lowmem|lmkd|kill|crash|SIGSEGV|OOM|ActivityManager|ActivityTaskManager|Capacitor|AndroidRuntime|DEBUG|libc|watchdog|Zygote/i.test(l));
  console.log(`      journal continu (${lignes.length} lignes), dernières lignes utiles :\n${utiles.slice(-80).map((l) => '      | ' + l.trim()).join('\n')}`);
};

let error = null;
try {
  const t0 = Date.now();
  const page = await launch(APK);
  // Suivi du démarrage (diagnostic si la WebView ne montre pas le titre).
  for (let k = 0; k < 8; k++) {
    const v = await page.evaluate(() => ({ url: location.href, ready: document.readyState, app: !!window.__kevawale, screen: document.getElementById('app')?.dataset.screen ?? null })).catch((err) => ({ err: String(err).slice(0, 120) }));
    console.log(`      démarrage +${k * 3} s : ${JSON.stringify(v)}`);
    if (v.screen === 'titre' || v.err) break;
    await sleep(3000);
  }
  await until(page, 'le jeu démarre', () => !!window.__kevawale && document.getElementById('app').dataset.screen === 'titre' && !!document.querySelector('[data-action=rapide]'), 60000);
  check(true, `appli ouverte et écran titre affiché en ${((Date.now() - t0) / 1000).toFixed(1)} s`);
  // Charge les polices depuis les fichiers de l'appli (elles ne sont lues qu'à leur premier usage).
  await page.evaluate(() => Promise.all(['400 20px Caprasimo', '700 20px Nunito'].map((f) => document.fonts.load(f))).then(() => document.fonts.ready)).catch(() => {});
  check(
    await page.evaluate(() => ['Caprasimo', 'Nunito'].every((n) => [...document.fonts].some((f) => f.family.replace(/"/g, '') === n && f.status === 'loaded'))),
    'polices embarquées chargées (hors ligne)',
  );
  check(await page.evaluate(() => window.Capacitor?.isNativePlatform() && document.documentElement.classList.contains('natif')), 'pont natif Capacitor actif');
  check((await sh('logcat -d -s Capacitor/Console:*')).includes(`KEVAWALE natif prêt v${VERSION}`), `plugin App branché (journal : « natif prêt v${VERSION} »)`);
  await sleep(1500);
  check(await page.evaluate(() => !navigator.serviceWorker?.controller), "pas de service worker dans l'appli (fichiers déjà embarqués)");
  check(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), 'portrait : aucun débordement horizontal');
  await shot('1-titre');

  // Menus au doigt ; le bouton retour fait comme leur bouton « Retour ».
  for (const [bouton, e] of [['regles', 'regles'], ['reglages', 'reglages'], ['rapide', 'rapide']]) {
    await tapOn(page, `[data-action=${bouton}]`);
    await until(page, `${e} au toucher`, (x) => document.getElementById('app').dataset.screen === x, 8000, e);
    await retourVers(page, `retour depuis ${e} : titre`, surEcran, 'titre');
  }
  // La Route des Maîtres : carte, premier maître ; le retour remonte d'un cran.
  await tapOn(page, '[data-action=campagne]');
  await until(page, 'carte des maîtres', () => document.getElementById('app').dataset.screen === 'campagne');
  await tapOn(page, '[data-master]:not(.locked)');
  await until(page, 'premier maître', () => document.getElementById('app').dataset.screen === 'maitre');
  await shot('2-maitre');
  await retourVers(page, 'retour depuis le maître : carte', surEcran, 'campagne');
  await retourVers(page, 'retour depuis la carte : titre', surEcran, 'titre');

  // Partie rapide contre l'IA la plus douce : trois coups en touchant les cases du plateau.
  await tapOn(page, '[data-action=rapide]');
  await until(page, 'partie rapide', () => !!document.querySelector('[data-level="1"]'));
  await tapOn(page, '[data-level="1"]');
  await tapOn(page, '[data-action=jouer]');
  if (!(await until(page, 'la partie commence', () => document.getElementById('app').dataset.screen === 'jeu' && !!window.__kevawale.game(), 20000))) throw new Error("la partie n'a pas commencé");
  let coups = 0;
  for (let k = 0; k < 6 && coups < 3; k++) {
    await enJeu(page);
    if (await jouerUnCoup(page)) coups++;
  }
  check(coups >= 3, `${coups} coups joués en touchant les cases du plateau`);
  await shot('3-partie');
  await enJeu(page);
  const fps = await measureFps(page);
  check(fps >= MIN_FPS, `cadence en partie : ${fps.toFixed(0)} images/s (minimum ${MIN_FPS} sur l'émulateur sans carte graphique)`);

  // Bouton retour en partie : pause ; une deuxième fois : la pause se referme.
  await enJeu(page);
  await retourVers(page, "retour en partie : pause (l'appli ne se ferme pas)", () => !!document.querySelector('[data-screen=pause]'));
  await shot('4-pause');
  await retourVers(page, 'retour en pause : la partie reprend', surEcran, 'jeu');

  // Arrière-plan (bouton accueil) : partie enregistrée (enveloppe { sum, data }), toujours là au retour.
  await page.evaluate(() => localStorage.removeItem('kevawale.save'));
  await homeAndBack();
  await sleep(1500);
  const sauve = await page.evaluate(() => { try { return !!JSON.parse(JSON.parse(localStorage.getItem('kevawale.save')).data).current; } catch { return false; } });
  if (!check(sauve && (await ecran(page)) === 'jeu', `après un passage en arrière-plan : partie enregistrée (${sauve}), toujours ouverte`)) await diag('après accueil');

  // Paysage (téléphone tenu à l'horizontale) : plateau entier.
  await rotate(page, 1);
  const land = await page.evaluate(() => {
    const g = window.__kevawale.game();
    const cases = g.pits.every((c) => c.x - c.r > -2 && c.x + c.r < innerWidth + 2 && c.y - c.r > -2 && c.y + c.r < innerHeight + 2);
    return { w: innerWidth, h: innerHeight, landscape: innerWidth > innerHeight, overflow: document.documentElement.scrollWidth > innerWidth + 1, cases };
  });
  check(land.landscape && !land.overflow && land.cases, `paysage : plateau entier (${JSON.stringify(land)})`);
  await shot('5-paysage');
  await rotate(page, 0);

  // Pause au doigt, « Quitter (partie gardée) », reprise proposée au titre, puis sortie.
  await retourVers(page, 'retour en partie : pause', () => !!document.querySelector('[data-screen=pause]'));
  await tapOn(page, '[data-screen=pause] [data-action=quitter]');
  if (!(await until(page, 'titre après « Quitter »', () => document.getElementById('app').dataset.screen === 'titre', 8000))) {
    // État de la page au moment de l'échec, pour savoir si le toucher a manqué le bouton ou si l'accueil n'a pas pu s'afficher.
    const etat = await page.evaluate(() => {
      const b = document.querySelector('[data-screen=pause] [data-action=quitter]');
      const r = b?.getBoundingClientRect();
      return { ecran: document.getElementById('app').dataset.screen, pause: !!document.querySelector('[data-screen=pause]'), bouton: r ? [Math.round(r.x), Math.round(r.y), Math.round(r.width), Math.round(r.height)] : null, vue: [innerWidth, innerHeight, devicePixelRatio], haut: window.visualViewport?.offsetTop ?? 0 };
    });
    console.log(`      état : ${JSON.stringify(etat)}`);
  }
  check(await page.evaluate(() => !!document.querySelector('[data-action=reprendre]')), 'partie gardée : « Reprendre la partie » proposé au titre');
  await sleep(800);
  await back();
  await sleep(2500);
  if (!check(!(await inForeground()), "retour depuis le titre : l'appli se ferme")) await diag('retour au titre');
} catch (e) {
  error = e;
  finJournal();
  if (/closed/.test(String(e))) {
    await diag('page de la WebView fermée').catch(() => {});
    console.log((await sh('logcat -d -v time').catch(() => '')).split('\n').filter((l) => /chromium|WebView|renderer|lowmem|lmkd|kill|crash|SIGSEGV|OOM/i.test(l)).slice(-40).map((l) => '      | ' + l.trim()).join('\n'));
  }
}
await finish(error);
