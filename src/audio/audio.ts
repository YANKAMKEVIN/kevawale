/**
 * Sons synthétisés (aucun fichier) : graines en bois, balafon, sanza, maracas.
 * La musique est générative : une gamme pentatonique sur un motif rythmique en 12/8.
 */

const PENTA = [0, 2, 4, 7, 9]; // pentatonique majeure
const midiHz = (m: number): number => 440 * Math.pow(2, (m - 69) / 12);

export class Audio {
  private ctx: AudioContext | null = null;
  private master: GainNode | null = null;
  private sfxBus: GainNode | null = null;
  private musicBus: GainNode | null = null;
  private noise: AudioBuffer | null = null;
  private musicTimer = 0;
  private nextBeat = 0;
  private beat = 0;
  private melody = 0;
  private sfxVol = 0.8;
  private musicVol = 0.5;
  private playing = false;

  /** Coupe le son quand l'appli passe derrière (true), le rend au retour (false). */
  suspend(on: boolean): void {
    if (!this.ctx) return;
    void (on ? this.ctx.suspend() : this.ctx.resume()).catch(() => {});
  }

  /** À appeler sur un geste de l'utilisateur (politique d'autoplay des navigateurs). */
  unlock(): void {
    if (this.ctx) {
      void this.ctx.resume();
      return;
    }
    const Ctor = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!Ctor) return;
    try {
      this.ctx = new Ctor();
    } catch {
      return;
    }
    const c = this.ctx;
    this.master = c.createGain();
    this.master.gain.value = 0.9;
    const comp = c.createDynamicsCompressor();
    this.master.connect(comp).connect(c.destination);
    this.sfxBus = c.createGain();
    this.musicBus = c.createGain();
    this.sfxBus.connect(this.master);
    this.musicBus.connect(this.master);
    this.applyVolumes();
    const len = c.sampleRate * 0.5;
    this.noise = c.createBuffer(1, len, c.sampleRate);
    const d = this.noise.getChannelData(0);
    for (let i = 0; i < len; i++) d[i] = Math.random() * 2 - 1;
    if (this.playing) this.startMusic();
  }

  setVolumes(sfx: number, music: number): void {
    this.sfxVol = sfx;
    this.musicVol = music;
    this.applyVolumes();
  }

  private applyVolumes(): void {
    if (this.sfxBus) this.sfxBus.gain.value = this.sfxVol;
    if (this.musicBus) this.musicBus.gain.value = this.musicVol * 0.35;
  }

  /** Une note de balafon : lame de bois frappée, calebasse résonante. */
  private balafon(midi: number, when: number, vol: number, bus: GainNode | null): void {
    const c = this.ctx;
    if (!c || !bus) return;
    const f = midiHz(midi);
    const env = c.createGain();
    env.gain.setValueAtTime(0, when);
    env.gain.linearRampToValueAtTime(vol, when + 0.004);
    env.gain.exponentialRampToValueAtTime(0.0008, when + 0.55);
    env.connect(bus);
    for (const [mult, amp] of [[1, 1], [3.93, 0.25], [9.8, 0.06]] as const) {
      const o = c.createOscillator();
      o.type = 'sine';
      o.frequency.value = f * mult;
      const g = c.createGain();
      g.gain.value = amp;
      o.connect(g).connect(env);
      o.start(when);
      o.stop(when + 0.6);
    }
    // Bourdonnement de la membrane (mirliton) typique du balafon.
    const buzz = c.createOscillator();
    buzz.type = 'sawtooth';
    buzz.frequency.value = f;
    const bf = c.createBiquadFilter();
    bf.type = 'bandpass';
    bf.frequency.value = f * 2;
    bf.Q.value = 8;
    const bg = c.createGain();
    bg.gain.setValueAtTime(vol * 0.05, when);
    bg.gain.exponentialRampToValueAtTime(0.0001, when + 0.25);
    buzz.connect(bf).connect(bg).connect(bus);
    buzz.start(when);
    buzz.stop(when + 0.3);
  }

  private click(when: number, freq: number, vol: number, dur = 0.05): void {
    const c = this.ctx;
    if (!c || !this.noise || !this.sfxBus) return;
    const src = c.createBufferSource();
    src.buffer = this.noise;
    const f = c.createBiquadFilter();
    f.type = 'bandpass';
    f.frequency.value = freq;
    f.Q.value = 3;
    const g = c.createGain();
    g.gain.setValueAtTime(vol, when);
    g.gain.exponentialRampToValueAtTime(0.0001, when + dur);
    src.connect(f).connect(g).connect(this.sfxBus);
    src.start(when, Math.random() * 0.4);
    src.stop(when + dur + 0.02);
  }

  /** Graine qui tombe dans une case : « toc » boisé, plus aigu à chaque graine. */
  drop(index: number, total: number): void {
    const c = this.ctx;
    if (!c || !this.sfxBus) return;
    const t = c.currentTime;
    const o = c.createOscillator();
    const base = 520 + (index / Math.max(1, total)) * 380 + Math.random() * 30;
    o.frequency.setValueAtTime(base * 1.6, t);
    o.frequency.exponentialRampToValueAtTime(base, t + 0.03);
    const g = c.createGain();
    g.gain.setValueAtTime(0.25, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + 0.09);
    o.connect(g).connect(this.sfxBus);
    o.start(t);
    o.stop(t + 0.1);
    this.click(t, 2800, 0.18, 0.03);
  }

  pick(): void {
    const c = this.ctx;
    if (!c) return;
    const t = c.currentTime;
    for (let i = 0; i < 4; i++) this.click(t + i * 0.018, 1800 + Math.random() * 900, 0.12, 0.04);
  }

  /** Capture : arpège de balafon, d'autant plus long que la chaîne est longue. */
  capture(chain: number, seeds: number): void {
    const c = this.ctx;
    if (!c) return;
    const t = c.currentTime;
    const root = 72 + chain * 2;
    const notes = seeds >= 3 ? [0, 4, 7, 12] : [0, 4, 7];
    notes.forEach((n, i) => this.balafon(root + n, t + i * 0.06, 0.32, this.sfxBus));
  }

  store(): void {
    const c = this.ctx;
    if (!c) return;
    const t = c.currentTime;
    for (let i = 0; i < 10; i++) this.click(t + i * 0.025, 3500 + Math.random() * 2000, 0.07, 0.05);
  }

  victory(): void {
    const c = this.ctx;
    if (!c) return;
    const t = c.currentTime + 0.05;
    [60, 64, 67, 72, 76, 79, 84].forEach((m, i) => this.balafon(m, t + i * 0.09, 0.35, this.sfxBus));
  }

  defeat(): void {
    const c = this.ctx;
    if (!c) return;
    const t = c.currentTime + 0.05;
    [67, 64, 62, 57].forEach((m, i) => this.balafon(m, t + i * 0.18, 0.28, this.sfxBus));
  }

  /** Étoile gagnée : note de balafon qui monte à chaque étoile, avec un éclat aigu. */
  star(index: number): void {
    const c = this.ctx;
    if (!c) return;
    const t = c.currentTime;
    this.balafon(79 + index * 4, t, 0.34, this.sfxBus);
    this.balafon(91 + index * 4, t + 0.05, 0.16, this.sfxBus);
  }

  ui(): void {
    const c = this.ctx;
    if (!c) return;
    this.balafon(84, c.currentTime, 0.12, this.sfxBus);
  }

  haptic(ms: number, enabled: boolean): void {
    if (!enabled) return;
    try {
      navigator.vibrate?.(ms);
    } catch {
      /* non pris en charge */
    }
  }

  /** Musique d'ambiance générative (balafon + sanza + maracas). */
  startMusic(): void {
    this.playing = true;
    if (!this.ctx || this.musicTimer) return;
    this.nextBeat = this.ctx.currentTime + 0.1;
    this.musicTimer = window.setInterval(() => this.schedule(), 100);
  }

  stopMusic(): void {
    this.playing = false;
    if (this.musicTimer) clearInterval(this.musicTimer);
    this.musicTimer = 0;
  }

  private schedule(): void {
    const c = this.ctx;
    if (!c || !this.musicBus || document.hidden) return;
    const spb = 60 / 96 / 3; // croches en 12/8 à 96 à la noire pointée
    while (this.nextBeat < c.currentTime + 0.3) {
      const b = this.beat % 12;
      const bar = Math.floor(this.beat / 12) % 8;
      const roots = [45, 45, 50, 52, 45, 45, 52, 50];
      const root = roots[bar] ?? 45;
      if (b === 0 || b === 7) this.balafon(root, this.nextBeat, 0.5, this.musicBus);
      // Cloche-timeline 12/8 (motif standard d'Afrique de l'Ouest et centrale).
      if ([0, 2, 4, 5, 7, 9, 11].includes(b)) this.shaker(this.nextBeat, b === 0 ? 0.09 : 0.05);
      if ([0, 3, 6, 8, 10].includes(b) && Math.random() < 0.8) {
        this.melody = Math.max(0, Math.min(9, this.melody + Math.floor(Math.random() * 3) - 1));
        const deg = PENTA[this.melody % 5] ?? 0;
        const oct = Math.floor(this.melody / 5) * 12;
        this.balafon(root + 24 + deg + oct, this.nextBeat, 0.22, this.musicBus);
      }
      this.nextBeat += spb;
      this.beat++;
    }
  }

  private shaker(when: number, vol: number): void {
    const c = this.ctx;
    if (!c || !this.noise || !this.musicBus) return;
    const src = c.createBufferSource();
    src.buffer = this.noise;
    const f = c.createBiquadFilter();
    f.type = 'highpass';
    f.frequency.value = 6000;
    const g = c.createGain();
    g.gain.setValueAtTime(0.0001, when);
    g.gain.linearRampToValueAtTime(vol, when + 0.01);
    g.gain.exponentialRampToValueAtTime(0.0001, when + 0.07);
    src.connect(f).connect(g).connect(this.musicBus);
    src.start(when, Math.random() * 0.4);
    src.stop(when + 0.1);
  }
}

export const audio = new Audio();
