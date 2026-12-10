import { legalMoves, preview, seedsOnSide, other, owner } from '../core/rules';
import type { Outcome, Player } from '../core/rules';
import type { AiProfile } from '../ai/search';
import type { AiClient } from '../ai/client';
import { audio } from '../audio/audio';
import { BoardView } from '../render/view';
import { TIMINGS } from '../render/seeds';
import { MISE_EN_PLACE, caseGuide, plateauNeuf } from '../render/ceremonie';
import { ampleur, titrePrise } from '../render/prise';
import { reducedMotion } from '../ui/celebrate';
import type { SeedEvent, Timing } from '../render/seeds';
import { h, initials, painting } from '../ui/dom';
import { ICONS } from '../ui/icons';
import { emblemeSvg } from '../ui/adversaire';
import type { Session } from './session';
import type { Settings } from '../save/schema';

export interface Side {
  name: string;
  status: string;
  portrait: string | null;
  accent: string;
  /** Niveau de partie rapide : son emblème remplace les initiales. */
  embleme?: number;
  /** Profil d'IA, ou null si ce camp est joué par un humain. */
  profile: AiProfile | null;
}

/** Portrait peint, emblème de niveau, ou initiales. */
function avatarDe(s: Side, p: Player): HTMLElement {
  if (s.portrait) return painting(s.portrait, 'avatar', s.name, initials(s.name));
  if (s.embleme) return h('div.painting.avatar.embleme', { html: emblemeSvg(s.embleme), 'data-embleme': String(s.embleme) });
  return h('div.painting.avatar.fallback', {}, h('span.monogram', {}, initials(s.name) || (p === 0 ? 'S' : 'N')));
}

export interface GameHooks {
  settings: () => Settings;
  /** Accélère tout (tests automatisés). */
  fast: boolean;
  onPersist: (s: Session) => void;
  onFinish: (s: Session, outcome: Outcome) => void;
  onMenu: () => void;
  /** Conseil pédagogique à afficher en début de partie. */
  lesson?: string;
  /** Tout premier lancement : une main fantôme montre le premier coup. */
  guide?: boolean;
}

const MIN_THINK_MS = 550;

/** Orchestration d'une partie à l'écran : tours, IA, animations, sons, interface. */
export class GameController {
  readonly root: HTMLElement;
  readonly view: BoardView;
  private readonly cards: HTMLElement[] = [];
  private readonly statuses: HTMLElement[] = [];
  private readonly scores: HTMLElement[] = [];
  private undoBtn: HTMLButtonElement;
  private hintBtn: HTMLButtonElement;
  private busy = false;
  /** Prise du coup en cours, annoncée au moment où la première case tombe. */
  private prise: { mover: Player; cases: number; graines: number } | null = null;
  private destroyed = false;
  private turnToken = 0;
  private fedWarned = false;
  private hand: HTMLElement | null = null;
  private handTimer = 0;
  private guided = false;

  constructor(
    parent: HTMLElement,
    readonly session: Session,
    private readonly sides: [Side, Side],
    private readonly ai: AiClient,
    private readonly hooks: GameHooks,
  ) {
    this.root = h('div.game', { 'data-screen': 'jeu' });
    parent.append(this.root);
    this.view = new BoardView(this.root, session.state);
    const top = h('div.hud.top');
    const bottom = h('div.hud.bottom');
    top.append(this.card(1));
    this.undoBtn = h('button.icon-btn', { 'aria-label': 'Annuler le dernier coup', title: 'Annuler', html: ICONS.undo, onclick: () => this.undo() });
    this.hintBtn = h('button.icon-btn', { 'aria-label': 'Conseil', title: 'Conseil', html: ICONS.hint, onclick: () => void this.hint() });
    const menuBtn = h('button.icon-btn', { 'aria-label': 'Menu', title: 'Menu', html: ICONS.menu, onclick: () => hooks.onMenu() });
    top.prepend(menuBtn);
    bottom.append(this.card(0), this.hintBtn, this.undoBtn);
    this.root.append(top, bottom);
    this.view.insets = { top: 74, bottom: 74 };
    this.view.resize();
    this.view.previewFn = (pit) => (this.hooks.settings().preview ? preview(this.session.state, pit) : null);
    this.view.onPick = (pit) => void this.humanMove(pit);
    this.view.onEvent = (e) => this.onSeedEvent(e);
    this.view.reduced = reducedMotion();
    this.canvasDown = () => this.dropHand();
    this.view.canvas.addEventListener('pointerdown', this.canvasDown);
    this.refresh();
    void this.opening();
  }

  private readonly canvasDown: () => void;

  /**
   * Ouverture d'une partie neuve : les deux joueurs se présentent, puis les 48 graines
   * sont versées des greniers dans les cases, comme on dresse le plateau à la main.
   */
  private async opening(): Promise<void> {
    if (!this.hooks.fast && this.session.plies === 0 && plateauNeuf(this.session.state)) {
      this.busy = true;
      this.refresh();
      this.duel();
      await new Promise((r) => setTimeout(r, 380));
      if (this.destroyed) return;
      await this.view.playSetup(MISE_EN_PLACE.pas, MISE_EN_PLACE.vol);
      if (this.destroyed) return;
      audio.store();
      audio.haptic(18, this.hooks.settings().haptics);
      this.busy = false;
      this.root.dataset.miseEnPlace = 'faite';
    }
    if (this.hooks.lesson) this.toast(this.hooks.lesson, 'info');
    await this.nextTurn();
  }

  /** Bandeau de duel : l'adversaire descend du haut, toi tu montes du bas. Ne bloque rien. */
  private duel(): void {
    const side = (p: Player) => {
      const s = this.sides[p];
      const avatar = avatarDe(s, p);
      avatar.style.setProperty('--accent', s.accent);
      return h(`div.duel-side.${p === 0 ? 'sud' : 'nord'}`, {}, avatar, h('div.duel-who', {}, h('div.duel-name', {}, s.name), h('div.duel-title', {}, s.status)));
    };
    const el = h('div.duel', { 'aria-hidden': 'true', 'data-duel': '' }, side(1), h('div.duel-contre', {}, h('span', {}, 'contre')), side(0));
    this.root.append(el);
    setTimeout(() => el.remove(), 2100);
  }

  /** Main fantôme : montre la case à jouer et son aperçu, jusqu'au premier toucher. */
  private offerGuide(): void {
    if (!this.hooks.guide || this.guided || this.hooks.fast) return;
    const legal = legalMoves(this.session.state);
    const pit = caseGuide(legal, (p) => preview(this.session.state, p)?.gain ?? 0);
    const c = this.view.pitCenter(pit);
    if (!c) return;
    this.guided = true;
    this.handTimer = window.setTimeout(() => {
      if (this.destroyed || !this.session.isHumanTurn() || this.busy) return;
      const hand = h('div.ghost-hand', { 'aria-hidden': 'true', html: ICONS.hand });
      hand.style.left = `${c.x}px`;
      hand.style.top = `${c.y}px`;
      hand.style.setProperty('--r', `${c.r}px`);
      this.root.append(hand);
      this.hand = hand;
      this.view.setGuide(pit);
    }, 700);
  }

  private dropHand(): void {
    clearTimeout(this.handTimer);
    this.hand?.remove();
    this.hand = null;
    this.view.setGuide(-1);
  }

  private card(p: Player): HTMLElement {
    const s = this.sides[p];
    const avatar = avatarDe(s, p);
    avatar.style.setProperty('--accent', s.accent);
    const status = h('div.status', {}, s.status);
    const score = h('div.score', { 'data-score': String(p) }, '0');
    const el = h('div.player-card', { 'data-side': String(p) }, avatar, h('div.who', {}, h('div.name', {}, s.name), status), score);
    this.cards[p] = el;
    this.statuses[p] = status;
    this.scores[p] = score;
    return el;
  }

  private timing(): Timing {
    return this.hooks.fast ? TIMINGS.instant : TIMINGS[this.hooks.settings().speed];
  }

  private refresh(): void {
    const st = this.session.state;
    const turn = st.turn;
    for (const p of [0, 1] as Player[]) {
      this.scores[p]!.textContent = String(this.view.field.count(12 + p));
      this.cards[p]!.classList.toggle('active', !this.session.outcome && turn === p);
    }
    const human = this.session.isHumanTurn() && !this.busy;
    this.undoBtn.disabled = !human || !this.session.canUndo();
    this.hintBtn.disabled = !human;
    this.root.dataset.turn = String(turn);
    this.root.dataset.busy = String(this.busy);
    this.root.dataset.human = String(human);
  }

  private setStatus(p: Player, text: string, thinking = false): void {
    const el = this.statuses[p];
    if (!el) return;
    el.textContent = text;
    el.classList.toggle('thinking', thinking);
  }

  private async nextTurn(): Promise<void> {
    if (this.destroyed) return;
    const token = ++this.turnToken;
    const st = this.session.state;
    if (this.session.outcome) return this.finish(this.session.outcome);
    const turn = st.turn;
    const side = this.sides[turn];
    this.setStatus(other(turn), this.sides[other(turn)].status);
    if (seedsOnSide(st.pits, other(turn)) === 0 && !this.fedWarned && side.profile === null) {
      this.fedWarned = true;
      this.toast('Ton adversaire n’a plus de graines : tu dois le nourrir.', 'info');
    }
    if (side.profile === null) {
      this.setStatus(turn, this.session.mode === 'duo' ? 'À toi de jouer' : 'À toi de jouer');
      this.view.setLegal(legalMoves(st));
      this.refresh();
      this.offerGuide();
      return;
    }
    this.view.setLegal([]);
    this.setStatus(turn, 'réfléchit', true);
    this.busy = true;
    this.refresh();
    const t0 = performance.now();
    const move = await this.ai.think(st, side.profile, 1000 + this.session.plies * 7919);
    const wait = this.hooks.fast ? 0 : MIN_THINK_MS - (performance.now() - t0);
    if (wait > 0) await new Promise((r) => setTimeout(r, wait));
    if (this.destroyed || token !== this.turnToken) return;
    this.setStatus(turn, side.status);
    await this.play(move);
  }

  private async humanMove(pit: number): Promise<void> {
    if (this.busy || !this.session.isHumanTurn() || !this.session.canPlay(pit)) return;
    audio.unlock();
    audio.pick();
    audio.haptic(12, this.hooks.settings().haptics);
    await this.play(pit);
  }

  private async play(pit: number): Promise<void> {
    this.dropHand();
    this.busy = true;
    this.view.setLegal([]);
    this.refresh();
    const mover = owner(pit);
    const r = this.session.apply(pit);
    this.hooks.onPersist(this.session);
    const graines = r.captures.reduce((a, c) => a + c.seeds, 0);
    this.prise = graines > 0 ? { mover, cases: r.captures.length, graines } : null;
    await this.view.playMove(r, mover, this.timing());
    if (this.destroyed) return;
    if (!this.view.field.matches(r.state)) this.view.reset(r.state); // filet de sécurité
    this.prise = null;
    if (r.grandSlam) this.toast('Grand chelem : capture annulée', 'info');
    if (r.sweep && r.outcome) this.toast(r.outcome.reason === 'famine' ? 'Famine : chacun ramasse son camp' : 'Partie bloquée : chacun ramasse son camp', 'info');
    this.busy = false;
    this.refresh();
    await this.nextTurn();
  }

  private onSeedEvent(e: SeedEvent): void {
    const s = this.hooks.settings();
    if (e.kind === 'drop') audio.drop(e.index, e.total);
    else if (e.kind === 'capture') {
      audio.capture(e.chain, e.seeds);
      audio.haptic(25 + e.seeds * 8, s.haptics);
      if (e.chain === 0 && this.prise) this.annoncerPrise(this.prise);
    } else if (e.kind === 'store') {
      audio.store();
      this.refresh();
    } else if (e.kind === 'sweep') audio.store();
  }

  private undo(): void {
    if (this.busy || !this.session.isHumanTurn()) return;
    if (!this.session.undo()) return;
    audio.ui();
    this.view.reset(this.session.state);
    this.hooks.onPersist(this.session);
    this.fedWarned = false;
    void this.nextTurn();
  }

  private async hint(): Promise<void> {
    if (this.busy || !this.session.isHumanTurn()) return;
    this.session.usedAssist = true;
    this.busy = true;
    this.refresh();
    const st = this.session.state;
    const move = await this.ai.think(st, { depth: 10, timeMs: 400, noise: 0, blunder: 0, hoard: 0.6, pressure: 0.8 }, 7);
    this.busy = false;
    if (this.destroyed || this.session.state !== st) return;
    this.view.showHint(move);
    this.hooks.onPersist(this.session);
    this.refresh();
  }

  /** Bandeau qui nomme la prise (« Double prise ! +6 »), du côté de celui qui prend. */
  private annoncerPrise(p: { mover: Player; cases: number; graines: number }): void {
    const force = ampleur(p);
    const titre = titrePrise(p);
    this.root.dataset.prise = titre;
    if (this.hooks.fast) return;
    const moi = p.mover === 0 || this.session.mode === 'duo';
    const qui = this.session.mode === 'duo' || p.mover === 1 ? this.sides[p.mover].name : null;
    this.root.querySelector('.prise')?.remove();
    const el = h(
      'div.prise',
      { class: `${moi ? 'moi' : 'eux'} f${force} ${p.mover === 0 ? 'bas' : 'haut'}`, role: 'status' },
      qui ? h('span.qui', {}, qui) : null,
      h('span.titre', {}, titre),
      h('span.gain', {}, `+${p.graines}`),
    );
    this.root.append(el);
    setTimeout(() => el.remove(), 1700);
  }

  toast(text: string, kind: 'big' | 'info' = 'big'): void {
    if (this.hooks.fast && kind === 'big') return;
    const el = h('div.toast', { class: kind === 'info' ? 'info' : undefined, role: 'status' }, text);
    this.root.append(el);
    setTimeout(() => el.remove(), kind === 'info' ? 3500 : 1700);
  }

  private finish(o: Outcome): void {
    this.view.setLegal([]);
    this.busy = false;
    this.refresh();
    const human: Player = 0;
    if (this.session.mode === 'duo' || o.winner === human) audio.victory();
    else if (o.winner !== null) audio.defeat();
    this.hooks.onFinish(this.session, o);
  }

  destroy(): void {
    this.destroyed = true;
    this.dropHand();
    this.ai.cancelAll();
    this.view.destroy();
    this.root.remove();
  }
}
