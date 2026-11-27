/// <reference lib="webworker" />
import { search } from './search';
import type { AiRequest, AiResponse } from './client';

/** Le calcul de l'IA tourne hors du fil principal : les animations restent fluides sur mobile. */
self.onmessage = (e: MessageEvent<AiRequest>) => {
  const { id, state, profile, seed } = e.data;
  try {
    const r = search(state, profile, seed);
    const msg: AiResponse = { id, move: r.move, depth: r.depth, nodes: r.nodes };
    (self as unknown as Worker).postMessage(msg);
  } catch (err) {
    const msg: AiResponse = { id, move: -1, depth: 0, nodes: 0, error: String(err) };
    (self as unknown as Worker).postMessage(msg);
  }
};
