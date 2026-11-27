type Attrs = Record<string, string | number | boolean | ((e: Event) => void) | undefined>;
type Child = Node | string | null | undefined | false;

/** Construit un élément DOM : h('button.primary', { onclick }, 'Jouer'). */
export function h<K extends keyof HTMLElementTagNameMap>(sel: K | `${K}.${string}` | `${K}#${string}`, attrs: Attrs = {}, ...children: Child[]): HTMLElementTagNameMap[K] {
  const [tagAndId, ...classes] = sel.split('.');
  const [tag, id] = (tagAndId as string).split('#');
  const el = document.createElement(tag as K);
  if (id) el.id = id;
  if (classes.length) el.className = classes.join(' ');
  for (const [k, v] of Object.entries(attrs)) {
    if (v === undefined || v === false) continue;
    if (k.startsWith('on') && typeof v === 'function') el.addEventListener(k.slice(2), v as EventListener);
    else if (k === 'class') el.className += ` ${String(v)}`;
    else if (k === 'html') el.innerHTML = String(v);
    else el.setAttribute(k, v === true ? '' : String(v));
  }
  for (const c of children) if (c !== null && c !== undefined && c !== false) el.append(c);
  return el;
}

export function clear(el: HTMLElement): void {
  while (el.firstChild) el.firstChild.remove();
}

const BASE = import.meta.env.BASE_URL;
export const asset = (name: string): string => `${BASE}assets/${name}`;

/** Image peinte avec repli élégant si le fichier manque encore. */
export function painting(name: string, cls: string, alt: string, fallback: string): HTMLElement {
  const wrap = h('div', { class: `painting ${cls}` });
  const img = h('img', { src: asset(`${name}.webp`), alt, loading: 'lazy', decoding: 'async' });
  img.addEventListener('error', () => {
    img.remove();
    wrap.classList.add('fallback');
    wrap.append(h('span.monogram', {}, fallback));
  });
  wrap.append(img);
  return wrap;
}

export function initials(name: string): string {
  return name
    .split(/\s+/)
    .filter((w) => /^[A-ZÉÈ]/.test(w))
    .map((w) => w[0])
    .slice(-2)
    .join('');
}
