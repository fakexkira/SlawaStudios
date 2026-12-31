// Where the eye is on the whole desktop. Claude's app does not say, so it is learned: each time the pointer crosses the eye,
// its place inside the eye and its place on the screen (told by AXON) give the answer.
export type Win = { x: number; y: number; w: number; h: number }
export type Point = { x: number; y: number }
// c: the eye's centre, measured from the top right corner of the Claude window. size: the eye in screen pixels.
export type Place = { dx: number; dy: number; w: number; h: number; from: { at: Point; screen: Point } | null }
export const START: Place = { dx: 230, dy: 210, w: 400, h: 230, from: null }

export function learn(p: Place, at: Point, screen: Point, win: Win): Place {
  let { w, h } = p
  const f = p.from
  if (f) {
    const u = at.x - f.at.x
    const v = at.y - f.at.y
    const pw = (screen.x - f.screen.x) / u
    const ph = (screen.y - f.screen.y) / v
    if (Math.abs(u) > 0.25 && pw > 120 && pw < 2400) w = pw
    if (Math.abs(v) > 0.25 && ph > 60 && ph < 1600) h = ph
  }
  const isFar = !f || Math.abs(at.x - f.at.x) > 0.25 || Math.abs(at.y - f.at.y) > 0.25
  return { w, h, dx: win.x + win.w - (screen.x + (0.5 - at.x) * w), dy: screen.y + (0.5 - at.y) * h - win.y, from: isFar ? { at, screen } : f }
}
export function aim(p: Place, screen: Point, win: Win): Point {
  const x = screen.x - (win.x + win.w - p.dx)
  const y = screen.y - (win.y + p.dy)
  const reach = 1 / (Math.hypot(x, y) + p.w * 0.35)
  return { x: x * reach * 0.62, y: y * reach * 0.46 }
}

// When a limit runs out at the pace so far. null: not before it resets.
export function runsOut(percent: number, resetsAt: number, windowMs: number, now: number): number | null {
  const gone = now - (resetsAt - windowMs)
  if (!resetsAt || percent <= 0 || gone < windowMs / 60) return null
  const hits = now + ((100 - percent) * gone) / percent
  return hits < resetsAt ? hits : null
}
