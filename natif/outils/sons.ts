/**
 * Banque de sons des versions natives, rendue hors ligne depuis le synthé du jeu web
 * (src/audio/audio.ts) : même balafon, mêmes graines, même musique en 12/8.
 * Les applis natives jouent ces fichiers avec les lecteurs du système (SoundPool, AVAudioEngine) :
 * aucune synthèse en direct, donc aucun coût processeur pendant la partie.
 *
 *   npm run natif:sons      # régénère natif/composeApp/src/commonMain/composeResources/files/sons/*.wav (déterministe)
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { OfflineAudioContext } from 'node-web-audio-api';
import { Audio } from '../../src/audio/audio';
import { mulberry32 } from '../../src/core/rng';

const RATE = 44100;
const OUT = new URL('../composeApp/src/commonMain/composeResources/files/sons/', import.meta.url);

interface Internals {
  ctx: unknown;
  master: unknown;
  sfxBus: unknown;
  musicBus: unknown;
  noise: unknown;
  balafon(midi: number, when: number, vol: number, bus: unknown): void;
  shaker(when: number, vol: number): void;
}

/** Monte le graphe du jeu web (bus, compresseur) sur un contexte hors ligne. */
function rig(seconds: number): { a: Audio; i: Internals; ctx: OfflineAudioContext } {
  const ctx = new OfflineAudioContext(1, Math.ceil(seconds * RATE), RATE);
  const a = new Audio();
  const i = a as unknown as Internals;
  const master = ctx.createGain();
  master.gain.value = 0.9;
  const comp = ctx.createDynamicsCompressor();
  master.connect(comp).connect(ctx.destination);
  const sfxBus = ctx.createGain();
  const musicBus = ctx.createGain();
  sfxBus.gain.value = 1;
  musicBus.gain.value = 0.35;
  sfxBus.connect(master);
  musicBus.connect(master);
  const len = RATE * 0.5;
  const noise = ctx.createBuffer(1, len, RATE);
  const d = noise.getChannelData(0);
  const r = mulberry32(42);
  for (let k = 0; k < len; k++) d[k] = r() * 2 - 1;
  Object.assign(i, { ctx, master, sfxBus, musicBus, noise });
  return { a, i, ctx };
}

function wav(samples: Float32Array): Buffer {
  const buf = Buffer.alloc(44 + samples.length * 2);
  buf.write('RIFF', 0);
  buf.writeUInt32LE(36 + samples.length * 2, 4);
  buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16);
  buf.writeUInt16LE(1, 20);
  buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(RATE, 24);
  buf.writeUInt32LE(RATE * 2, 28);
  buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34);
  buf.write('data', 36);
  buf.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((v, k) => buf.writeInt16LE(Math.round(Math.max(-1, Math.min(1, v)) * 32767), 44 + k * 2));
  return buf;
}

/** Retire le silence final (seuil -66 dB) pour des fichiers courts. */
function trim(s: Float32Array): Float32Array {
  let end = s.length;
  while (end > 1 && Math.abs(s[end - 1] ?? 0) < 0.0005) end--;
  return s.slice(0, Math.min(s.length, end + Math.round(RATE * 0.01)));
}

async function render(name: string, seconds: number, play: (a: Audio, i: Internals) => void): Promise<void> {
  const real = Math.random;
  Math.random = mulberry32([...name].reduce((h, c) => h * 31 + c.charCodeAt(0), 7) >>> 0);
  try {
    const { a, i, ctx } = rig(seconds);
    play(a, i);
    const out = await ctx.startRendering();
    writeFileSync(new URL(`${name}.wav`, OUT), wav(trim(out.getChannelData(0))));
  } finally {
    Math.random = real;
  }
}

/** Musique : 16 mesures de 12/8 (40 s), bouclage sans couture (la résonance finale revient au début). */
async function music(): Promise<void> {
  const real = Math.random;
  Math.random = mulberry32(2026);
  const spb = 60 / 96 / 3;
  const beats = 16 * 12;
  const loopLen = Math.round(beats * spb * RATE);
  const tail = RATE;
  try {
    const { i, ctx } = rig(beats * spb + tail / RATE);
    const PENTA = [0, 2, 4, 7, 9];
    let melody = 0;
    for (let beat = 0; beat < beats; beat++) {
      const when = beat * spb + 0.002;
      const b = beat % 12;
      const bar = Math.floor(beat / 12) % 8;
      const roots = [45, 45, 50, 52, 45, 45, 52, 50];
      const root = roots[bar] ?? 45;
      if (b === 0 || b === 7) i.balafon(root, when, 0.5, i.musicBus);
      if ([0, 2, 4, 5, 7, 9, 11].includes(b)) i.shaker(when, b === 0 ? 0.09 : 0.05);
      if ([0, 3, 6, 8, 10].includes(b) && Math.random() < 0.8) {
        melody = Math.max(0, Math.min(9, melody + Math.floor(Math.random() * 3) - 1));
        const deg = PENTA[melody % 5] ?? 0;
        const oct = Math.floor(melody / 5) * 12;
        i.balafon(root + 24 + deg + oct, when, 0.22, i.musicBus);
      }
    }
    const out = (await ctx.startRendering()).getChannelData(0);
    const loop = out.slice(0, loopLen);
    for (let k = 0; k < tail && loopLen + k < out.length; k++) loop[k] = (loop[k] ?? 0) + (out[loopLen + k] ?? 0);
    writeFileSync(new URL('musique.wav', OUT), wav(loop));
  } finally {
    Math.random = real;
  }
}

/** Nombre de variantes de « graine qui tombe » (la hauteur monte au fil du semis). */
export const DROP_VARIANTS = 8;

async function main(): Promise<void> {
  mkdirSync(OUT, { recursive: true });
  for (let k = 0; k < DROP_VARIANTS; k++) await render(`graine_${k}`, 0.3, (a) => a.drop(k, DROP_VARIANTS - 1));
  await render('prise', 0.3, (a) => a.pick());
  await render('grenier', 0.5, (a) => a.store());
  await render('interface', 0.8, (a) => a.ui());
  await render('victoire', 1.6, (a) => a.victory());
  await render('defaite', 1.5, (a) => a.defeat());
  for (let k = 0; k < 3; k++) await render(`etoile_${k}`, 0.9, (a) => a.star(k));
  for (let chain = 0; chain < 4; chain++) {
    await render(`capture_${chain}_petite`, 1, (a) => a.capture(chain, 2));
    await render(`capture_${chain}_grande`, 1, (a) => a.capture(chain, 3));
  }
  await music();
  console.log('sons rendus dans composeApp/src/commonMain/composeResources/files/sons');
}

void main();
