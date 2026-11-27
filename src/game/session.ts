import { initialState, isLegal, play } from '../core/rules';
import type { GameState, MoveResult, Outcome, Player } from '../core/rules';
import type { Mode, SavedGame } from '../save/schema';

/**
 * Une partie : état courant, historique (pour le retour arrière et la sauvegarde)
 * et drapeaux d'assistance. Ne connaît ni l'affichage ni l'IA.
 */
export class Session {
  readonly mode: Mode;
  readonly masterId: string | null;
  readonly level: number;
  readonly starter: Player;
  private states: GameState[];
  private readonly moves: number[] = [];
  private results: MoveResult[] = [];
  usedAssist = false;
  outcome: Outcome | null = null;
  /** Le camp humain (0 = Sud). En duo, les deux camps sont humains. */
  readonly human: Player = 0;

  constructor(opts: { mode: Mode; masterId?: string | null; level?: number; starter: Player }) {
    this.mode = opts.mode;
    this.masterId = opts.masterId ?? null;
    this.level = opts.level ?? 3;
    this.starter = opts.starter;
    this.states = [initialState(opts.starter)];
  }

  get state(): GameState {
    return this.states[this.states.length - 1] as GameState;
  }

  get plies(): number {
    return this.moves.length;
  }

  get lastResult(): MoveResult | null {
    return this.results[this.results.length - 1] ?? null;
  }

  get history(): readonly number[] {
    return this.moves;
  }

  /** Vrai si c'est à un humain de jouer. */
  isHumanTurn(): boolean {
    if (this.outcome) return false;
    return this.mode === 'duo' || this.state.turn === this.human;
  }

  canPlay(pit: number): boolean {
    return !this.outcome && isLegal(this.state, pit);
  }

  apply(pit: number): MoveResult {
    if (this.outcome) throw new Error('Partie terminée');
    const r = play(this.state, pit);
    this.states.push(r.state);
    this.moves.push(pit);
    this.results.push(r);
    if (r.outcome) this.outcome = r.outcome;
    return r;
  }

  /** Revient au dernier tour humain. Renvoie faux si impossible. */
  undo(): boolean {
    if (this.moves.length === 0) return false;
    const target = this.mode === 'duo' ? this.moves.length - 1 : this.lastHumanIndex();
    if (target < 0) return false;
    this.states = this.states.slice(0, target + 1);
    this.moves.length = target;
    this.results = this.results.slice(0, target);
    this.outcome = null;
    this.usedAssist = true;
    return true;
  }

  canUndo(): boolean {
    return this.mode === 'duo' ? this.moves.length > 0 : this.lastHumanIndex() >= 0;
  }

  /** Indice (dans l'historique) du dernier coup joué par l'humain. */
  private lastHumanIndex(): number {
    for (let i = this.moves.length - 1; i >= 0; i--) {
      if ((this.states[i] as GameState).turn === this.human) return i;
    }
    return -1;
  }

  /** L'humain abandonne : victoire de l'adversaire. */
  resign(): Outcome {
    this.outcome = { over: true, winner: this.mode === 'duo' ? (this.state.turn === 0 ? 1 : 0) : 1, reason: 'abandon' };
    return this.outcome;
  }

  toSaved(): SavedGame {
    return { mode: this.mode, masterId: this.masterId, level: this.level, starter: this.starter, moves: this.moves.slice(), usedAssist: this.usedAssist };
  }

  /** Reconstruit une partie en rejouant ses coups ; null si la liste est incohérente. */
  static fromSaved(g: SavedGame): Session | null {
    const s = new Session({ mode: g.mode, masterId: g.masterId, level: g.level, starter: g.starter });
    for (const m of g.moves) {
      if (!s.canPlay(m)) return null;
      s.apply(m);
    }
    if (s.outcome) return null; // une partie finie n'est pas « en cours »
    s.usedAssist = g.usedAssist;
    return s;
  }
}
