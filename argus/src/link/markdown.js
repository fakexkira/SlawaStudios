// Small, safe Markdown: builds DOM nodes, never parses HTML.
const el = (t, c, ...k) => { const e = document.createElement(t); if (c) e.className = c; e.append(...k); return e; };
export function inline(s) {
  const out = document.createDocumentFragment(), re = /`([^`]+)`|\*\*([^*]+)\*\*|\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)|(https?:\/\/[^\s<>)\]]+)|(?<![\w*])\*([^*\s][^*]*)\*(?!\w)/g; let i = 0;
  for (const m of s.matchAll(re)) {
    out.append(s.slice(i, m.index)); i = m.index + m[0].length;
    if (m[1]) out.append(el('code', '', m[1])); else if (m[2]) out.append(el('strong', '', inline(m[2]))); else if (m[6]) out.append(el('em', '', m[6]));
    else { const a = el('a', '', m[3] || m[5]); a.href = m[4] || m[5]; a.target = '_blank'; a.rel = 'noreferrer'; out.append(a); }
  }
  out.append(s.slice(i)); return out;
}
export function markdown(src) {
  const root = document.createDocumentFragment(), L = src.split('\n'); let i = 0;
  const cells = r => r.replace(/^\||\|$/g, '').split('|').map(c => c.trim());
  while (i < L.length) {
    const l = L[i];
    if (/^\s*```/.test(l)) { const b = []; i++; while (i < L.length && !/^\s*```/.test(L[i])) b.push(L[i++]); i++; root.append(el('pre', '', el('code', '', b.join('\n')))); }
    else if (/^#{1,6}\s/.test(l)) { root.append(el('h4', '', inline(l.replace(/^#+\s/, '')))); i++; }
    else if (/^\s*\|.*\|\s*$/.test(l) && /^\s*\|[\s:|-]+\|\s*$/.test(L[i + 1] || '')) { const t = el('table'); t.append(el('tr', '', ...cells(l.trim()).map(c => el('th', '', inline(c))))); i += 2; while (i < L.length && /^\s*\|/.test(L[i])) t.append(el('tr', '', ...cells(L[i++].trim()).map(c => el('td', '', inline(c))))); root.append(t); }
    else if (/^\s*([-*]|\d+[.)])\s/.test(l)) { const ol = /^\s*\d/.test(l), list = el(ol ? 'ol' : 'ul'); if (ol) list.start = parseInt(l); while (i < L.length && /^\s*([-*]|\d+[.)])\s/.test(L[i]) && /^\s*\d/.test(L[i]) === ol) list.append(el('li', '', inline(L[i++].replace(/^\s*([-*]|\d+[.)])\s+/, '')))); root.append(list); }
    else if (!l.trim()) i++;
    else { const b = []; while (i < L.length && L[i].trim() && !/^\s*(```|#{1,6}\s|[-*]\s|\d+[.)]\s|\|)/.test(L[i])) b.push(L[i++]); if (!b.length) b.push(L[i++]); root.append(el('p', '', inline(b.join('\n')))); }
  }
  return root;
}
