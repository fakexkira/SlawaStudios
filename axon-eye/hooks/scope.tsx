import type { ClientModule } from 'claude-code'

import { hash } from './draw'

// Only to be looked at: a globe of characters that turns faster while Claude works, and bytes running below it.
type Props = { width: number; height: number; isBusy: boolean; pulse: number }
type State = { t: number }
const INKS = ['#2e3036', '#55575d', '#85878d', '#c4c5c8', '#e07a3c']
const POINTS = Array.from({ length: 900 }, (_, i) => {
  const y = 1 - (2 * (i + 0.5)) / 900
  const r = Math.sqrt(1 - y * y)
  const a = i * 2.399963
  const lon = ((a % 6.2832) / 6.2832) * 24
  return { x: Math.cos(a) * r, y, z: Math.sin(a) * r, isLand: hash(Math.floor(lon / 3), Math.floor(y * 4) + 9) > 0.45 }
})
let turn = 0

const Scope: ClientModule<Props, State> = (props, surface) => {
  const { Box, Text } = surface.elements
  if (surface.state === undefined) {
    surface.setState({ t: 0 })
    let t = 0
    surface.every(60, () => {
      if (surface.isMotionReduced || !surface.isWindowFocused) return
      surface.setState({ t: ++t })
    })
  }
  const t = surface.state?.t ?? 0
  const W = props.width
  const H = props.height
  const globe = H - 4
  turn += props.isBusy ? 0.05 : 0.018
  const s = Math.sin(turn)
  const c = Math.cos(turn)
  const cells = new Map<number, { z: number; ch: string; ink: number }>()
  const scan = ((t % 90) / 90) * 2.4 - 1.2
  for (const p of POINTS) {
    const x = p.x * c + p.z * s
    const z = p.z * c - p.x * s
    if (z < -0.25) continue
    const col = Math.round(W / 2 + x * (globe - 1) * 1.02)
    const row = Math.round((globe - 1) / 2 + (p.y * 0.95 - z * 0.12) * (globe - 1) * 0.5)
    if (col < 0 || col >= W || row < 0 || row >= globe) continue
    const k = row * W + col
    const old = cells.get(k)
    if (old && old.z > z) continue
    const isScan = Math.abs(p.y - scan) < 0.07 && z > 0
    cells.set(k, { z, ch: isScan ? '#' : p.isLand ? (z > 0.5 ? '@' : '%') : '.', ink: isScan ? 4 : p.isLand ? (z > 0.55 ? 3 : z > 0.1 ? 2 : 1) : z > 0.4 ? 1 : 0 })
  }
  const rows = Array.from({ length: globe }, (_, y) => {
    const spans: { ink: number; text: string }[] = []
    for (let x = 0; x < W; x++) {
      const cell = cells.get(y * W + x)
      const ink = cell?.ink ?? spans.at(-1)?.ink ?? 0
      const last = spans.at(-1)
      if (last && last.ink === ink) last.text += cell?.ch ?? ' '
      else spans.push({ ink, text: cell?.ch ?? ' ' })
    }
    return spans
  })
  const n = Math.floor((W - 6) / 3)
  for (let r = 0; r < 3; r++) {
    const head = Math.floor(t / 2) % (n * 3)
    const spans = [{ ink: 1, text: `${(0x7f00 + Math.floor(t / 2 / (n * 3)) * 3 + r).toString(16)}  ` }]
    for (let i = 0; i < n; i++) spans.push({ ink: r * n + i === head ? 4 : r * n + i < head && head - (r * n + i) < 6 ? 3 : 1, text: `${Math.floor(hash(r * n + i, Math.floor((t + i * 7) / 60) + props.pulse) * 256).toString(16).padStart(2, '0')} ` })
    rows.push(spans)
  }
  return (
    <Box flexDirection="column" width={W} height={H}>
      {rows.map(spans => (
        <Text wrap="truncate">
          {spans.map(x => (
            <Text color={INKS[x.ink] ?? '#85878d'}>{x.text}</Text>
          ))}
        </Text>
      ))}
    </Box>
  )
}
export default Scope
