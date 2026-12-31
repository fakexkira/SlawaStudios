// One frame of the eye as rows of coloured characters. The moving eye and the still picture for phones both use it.
export type Span = { ink: string; text: string }
export type Gaze = { x: number; y: number; open: number }

const CODE = 'const eye=()=>{look(you);if(x<0)return;for(;;)await next(e)}//0x7f3a!=null&&{fn:[0,1]}'
const INK = '.:-=+*oahkbdpqwmZO0QLCJUYXzcvunxrjft'
export const hash = (a: number, b: number) => {
  const s = Math.sin(a * 127.1 + b * 311.7) * 43758.5453
  return s - Math.floor(s)
}
export const clamp = (v: number, a = 0, b = 1) => Math.max(a, Math.min(b, v))
const LEVELS = 9
const grey = (v: number) => {
  const c = Math.round(26 + 214 * (v / LEVELS))
  return `rgb(${c},${c},${Math.min(255, c + 3)})`
}
const tint = (v: number, r: number, g: number, b: number) => {
  const k = 0.22 + 0.78 * (v / LEVELS)
  return `rgb(${Math.round(r * k)},${Math.round(g * k)},${Math.round(b * k)})`
}

export function frame(W: number, H: number, mood: string, gaze: Gaze, t: number): Span[][] {
  const isBusy = mood === 'busy'
  const isThinking = mood === 'thinking'
  const isAlarmed = mood === 'waiting'
  const isGlitch = t > 0 && hash(Math.floor(t / 5), 8) > 0.955
  const pupil = 0.24 + 0.05 * Math.sin(t / 11) + (isThinking ? 0.08 * Math.sin(t / 3) : 0) - (isAlarmed ? 0.07 : 0)
  const rows: Span[][] = []
  for (let y = 0; y < H; y++) {
    const shove = isGlitch && hash(y, Math.floor(t / 2)) > 0.72 ? Math.round((hash(y, t) - 0.5) * 9) : 0
    const spans: Span[] = []
    for (let cx = 0; cx < W; cx++) {
      const x = cx + shove
      const u = ((x + 0.5) / W) * 2 - 1
      const v = ((y + 0.5) / H) * 2 - 1
      // The almond: a slit that is highest a little toward the nose, corners slightly tilted.
      const w = clamp(1 - Math.abs(u / 0.93) ** 2.1)
      const mid = 0.06 - u * 0.07
      const up = mid - 0.74 * w ** 0.72 * gaze.open
      const down = mid + 0.56 * w ** 0.85 * (0.35 + 0.65 * gaze.open)
      let ink = ''
      let ch = ' '
      if (v > up && v < down && w > 0.02) {
        // A row is about twice as tall as a column is wide.
        const dx = (u - gaze.x) * (W / H) * 0.5
        const dy = v - mid - gaze.y * 0.7
        const d = Math.hypot(dx, dy)
        const R = 0.64
        const shade = clamp((v - up) * 3.4 + 0.12) * clamp((down - v) * 6 + 0.3)
        if (Math.hypot(dx + 0.17, dy + 0.2) < 0.085) {
          ink = grey(LEVELS)
          ch = '@'
        } else if (d < pupil) {
          ink = grey(0)
          ch = d > pupil - 0.05 ? ':' : ' '
        } else if (d < R) {
          const a = Math.atan2(dy, dx)
          const k = (d - pupil) / (R - pupil)
          const thread = 0.5 + 0.5 * Math.sin(a * 23 + Math.sin(a * 7) * 2.2 + k * 2.5)
          const l = clamp((0.42 + 0.66 * thread * (1 - Math.abs(k - 0.4))) * (k > 0.84 ? 0.3 : 1) * shade)
          const level = Math.round(l * LEVELS)
          ink = isAlarmed ? tint(level, 235, 52, 40) : isThinking || isBusy ? tint(level, 238, 128, 52) : grey(level)
          ch = INK[Math.floor(clamp(l * 1.1) * (INK.length - 1))] ?? '.'
        } else {
          const vein = Math.abs(Math.sin(u * 13 + Math.sin(v * 9 + u * 4) * 1.6)) < 0.09 && Math.abs(u) > 0.5
          const level = Math.round(clamp((0.3 + 0.14 * hash(x, y)) * (1 - 0.45 * Math.abs(u)) * shade) * LEVELS)
          ink = vein ? tint(level + 2, 150, 48, 44) : grey(level)
          ch = vein ? '~' : hash(x, y + 50) > 0.8 ? (CODE[(x * 3 + y * 17) % CODE.length] ?? '.') : hash(x, y + 9) > 0.5 ? '.' : ' '
        }
      } else {
        const edge = Math.min(Math.abs(v - up), Math.abs(v - down))
        const lid = w > 0.02 && edge < (v < mid ? 0.12 : 0.075)
        const crease = w > 0.1 && Math.abs(v - (up - 0.24)) < 0.06
        const lash = v < up && v > up - 0.3 && w > 0.12 && (x + Math.round((v - up) * 9 * Math.sign(u))) % 5 === 0
        const dust = hash(x, y + Math.floor(t / 9 + hash(x, y) * 40) * 0.37)
        if (lid) {
          ink = grey(7)
          ch = v < mid ? '#' : '='
        } else if (lash) {
          ink = grey(5)
          ch = u < -0.15 ? '\\' : u > 0.15 ? '/' : '|'
        } else if (crease) {
          ink = grey(3)
          ch = '-'
        } else if (dust > 0.8) {
          ink = grey(dust > 0.985 ? 4 : 1)
          ch = CODE[(x * 7 + y * 13 + Math.floor(t / 30)) % CODE.length] ?? '.'
        }
      }
      if (ch === ' ') ink = spans.at(-1)?.ink ?? grey(0)
      const last = spans.at(-1)
      if (last && last.ink === ink) last.text += ch
      else spans.push({ ink, text: ch })
    }
    rows.push(spans)
  }
  return rows
}

// A still picture, for apps that cannot run the moving one.
export function picture(mood: string, W = 46, H = 17): string {
  const cw = 7.2
  const ch = 14
  const safe = (x: string) => x.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')
  const gaze = { x: mood === 'busy' ? 0.2 : 0, y: mood === 'thinking' ? -0.2 : 0, open: mood === 'waiting' ? 1.12 : 1 }
  let out = ''
  frame(W, H, mood, gaze, 0).forEach((row, y) => {
    let x = 0
    for (const s of row) {
      if (s.text.trim()) {
        const lead = s.text.length - s.text.trimStart().length
        const text = s.text.trim()
        out += `<text x="${((x + lead) * cw).toFixed(1)}" y="${(y * ch + 11).toFixed(0)}" textLength="${(text.length * cw).toFixed(1)}" lengthAdjust="spacingAndGlyphs" fill="${s.ink}">${safe(text).replaceAll(' ', '\u00a0')}</text>`
      }
      x += s.text.length
    }
  })
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${(W * cw).toFixed(0)} ${H * ch}" width="${(W * cw).toFixed(0)}" height="${H * ch}"><rect width="100%" height="100%" fill="#0b0b0d"/><g font-family="Menlo,Consolas,'DejaVu Sans Mono',monospace" font-size="12">${out}</g></svg>`
}
