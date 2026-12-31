import type { ClientModule } from 'claude-code'

import { clamp, frame, hash } from './draw'

// The eye. It runs where it is drawn, so it stays smooth while Claude works.
type Props = { mood: string; width: number; height: number; at?: { x: number; y: number } | null }
type State = { t: number }

// Where it looks is kept outside the state: the pointer moves far more often than a frame is drawn.
const seen = { x: 0, y: 0, isNear: false }
const gaze = { x: 0, y: 0, tx: 0, ty: 0, until: 0, blinkAt: 40, open: 1 }

const Eye: ClientModule<Props, State> = (props, surface) => {
  const { Box, Text } = surface.elements
  const W = props.width
  const H = props.height
  if (surface.state === undefined) {
    surface.setState({ t: 0 })
    let t = 0
    let ticks = 0
    surface.every(35, () => {
      // Asks where the cursor is on the screen. No answer means AXON is not running, and then only the pointer in here counts.
      if (++ticks % 2 === 0) surface.post({ x: seen.x, y: seen.y, isNear: seen.isNear })
      if (surface.isMotionReduced) return
      surface.setState({ t: ++t })
    })
    surface.onPointer(e => {
      seen.isNear = e.type !== 'leave'
      seen.x = (((e.fine?.x ?? e.x + 0.5) / W) * 2) - 1
      seen.y = (((e.fine?.y ?? e.y + 0.5) / H) * 2) - 1
    })
  }
  const f = surface.state?.t ?? 0
  const t = Math.floor(f / 2)
  const isBusy = props.mood === 'busy'
  const isThinking = props.mood === 'thinking'
  const isAlarmed = props.mood === 'waiting'

  if (seen.isNear) {
    gaze.tx = clamp(seen.x, -1, 1) * 0.55
    gaze.ty = clamp(seen.y, -1, 1) * 0.42
    gaze.until = t + 12
  } else if (props.at) {
    gaze.tx = clamp(props.at.x, -0.55, 0.55)
    gaze.ty = clamp(props.at.y, -0.42, 0.42)
    gaze.until = t + 6
  } else if (t > gaze.until) {
    if (isBusy) {
      // Reading along: small steps to the right, then back to the next line.
      gaze.tx = gaze.tx > 0.36 ? -0.42 : gaze.tx + 0.1 + hash(t, 1) * 0.12
      gaze.ty = 0.12 + hash(Math.floor(t / 40), 2) * 0.2
      gaze.until = t + 3 + Math.floor(hash(t, 3) * 4)
    } else {
      gaze.tx = isAlarmed ? 0 : (hash(t, 4) - 0.5) * 0.9
      gaze.ty = isThinking ? -0.32 : isAlarmed ? 0 : (hash(t, 5) - 0.5) * 0.4
      gaze.until = t + 14 + Math.floor(hash(t, 6) * 42)
    }
  }
  gaze.x += (gaze.tx - gaze.x) * 0.26
  gaze.y += (gaze.ty - gaze.y) * 0.26
  if (t > gaze.blinkAt + 5) gaze.blinkAt = t + (isAlarmed ? 90 : 35) + Math.floor(hash(t, 7) * 80)
  const isShut = t >= gaze.blinkAt && t < gaze.blinkAt + 3
  gaze.open += ((isShut ? 0.03 : isAlarmed ? 1.12 : isBusy ? 0.86 : 1) - gaze.open) * 0.42

  const rowsOut = frame(W, H, props.mood, gaze, t).map(spans => (
    <Text wrap="truncate">
      {spans.map(s => (
        <Text color={s.ink}>{s.text}</Text>
      ))}
    </Text>
  ))
  return (
    <Box flexDirection="column" width={W} height={H}>
      {rowsOut}
    </Box>
  )
}
export default Eye
