import { search } from './search';
import type { AiProfile } from './search';
import type { GameState } from '../core/rules';

export interface AiRequest {
  id: number;
  state: GameState;
  profile: AiProfile;
  seed: number;
}
export interface AiResponse {
  id: number;
  move: number;
  depth: number;
  nodes: number;
  error?: string;
}

/** Lance la recherche dans un Web Worker ; repli sur le fil principal si indisponible. */
export class AiClient {
  private worker: Worker | null = null;
  private next = 1;
  private pending = new Map<number, (r: AiResponse) => void>();

  constructor() {
    try {
      this.worker = new Worker(new URL('./worker.ts', import.meta.url), { type: 'module' });
      this.worker.onmessage = (e: MessageEvent<AiResponse>) => {
        const cb = this.pending.get(e.data.id);
        this.pending.delete(e.data.id);
        cb?.(e.data);
      };
      this.worker.onerror = () => {
        this.worker = null;
      };
    } catch {
      this.worker = null;
    }
  }

  async think(state: GameState, profile: AiProfile, seed: number): Promise<number> {
    const id = this.next++;
    if (this.worker) {
      const res = await new Promise<AiResponse>((resolve) => {
        this.pending.set(id, resolve);
        this.worker?.postMessage({ id, state, profile, seed } satisfies AiRequest);
      });
      if (res.move >= 0) return res.move;
    }
    await new Promise((r) => setTimeout(r, 0));
    return search(state, profile, seed).move;
  }

  /** Oublie les réponses en attente (partie quittée). */
  cancelAll(): void {
    this.pending.clear();
  }
}
