import type { On } from 'claude-code'
import { expect, mock, test } from 'claude-code/testing'

import { aim, learn, runsOut, START } from '../hooks/where'

const pane = (placement: 'dock' | 'widget' = 'dock') =>
  ({ plugin: 'axon-eye', component: 'Pane', requestId: 'axon-eye', props: { title: 'AXON', isFocused: false, bodyColumns: 48, placement, scroll: { offset: 0, bodyRows: 40 }, view: {} } }) as const

let clock: ReturnType<typeof mock.clock>
const world = (on: On, asked: string[] = [], sent: string[] = [], reply = 'It is stuck on tests. Again.') => {
  clock = mock.clock(on)
  on('command.register', () => ({ value: { command: 'eye' } }))
  on('ui.open', () => ({ value: { isPlaced: true } }))
  on('session.start', (_, e) => ({ cwd: e.cwd }))
  on('session.model', () => ({ value: 'claude-test' }))
  on('session.turns', () => ({ value: 3 }))
  on('session.surfaces', () => ({ value: ['mobile'] }))
  on('agent.list', () => ({ value: [] }))
  on('session.usage', () => ({ value: { startedAt: 0, context: { window: 200000, tokens: 150000, percent: 75 }, rateLimits: [{ kind: 'five_hour', percentUsed: 41 }], cost: { usd: 1.234 } } }))
  on('session.messages', () => ({ value: [{ role: 'assistant', text: 'Running the tests.', toolUses: [{ tool_use_id: 'old', tool: 'Edit', input: { file_path: '/a/main.ts' }, text: 'ok' }] }] }))
  on('tool.call', (_, e) => (e.tool === 'Bash' ? { result: {}, isError: true, text: 'boom' } : { result: {} }) as never)
  on('turn.complete', (_, e) => ({ text: e.answer }) as never)
  on('session.state', (_, e) => ({ status: e.status }))
  on('model.complete', (_, e) => {
    asked.push(e.prompt)
    return { value: { isAnswered: true, text: reply, usage: { input_tokens: 1, output_tokens: 1, cache_read_input_tokens: 0, cache_creation_input_tokens: 0 } } } as never
  })
  on('prompt.submit', (_, e) => {
    sent.push(e.text)
    return { text: e.text } as never
  })
  on('store.get', () => ({ value: undefined }) as never)
  on('store.set', () => ({ value: { isSet: true } }) as never)
  on('audio.speak', () => {
    throw new Error('no synthesizer')
  })
}
const start = { cwd: '/', surface: 'desktop', isInteractive: true } as const

test('it draws everywhere, docked and small', async ($, on) => {
  world(on)
  await $.session.start(start)
  await $.tool.call({ tool: 'Read', file_path: '/a/x' } as never)
  for (const surface of ['desktop', 'terminal', 'vscode', 'mobile'] as const)
    for (const seat of ['dock', 'widget'] as const) {
      const ui = await $.ui.mount({ ...pane(seat), surface })
      expect((await ui.find({ type: 'Text', text: /150k of 200k, 75%/ }))?.text).toBe('150k of 200k, 75%')
      await ui.unmount()
    }
})

test('the eye moves, follows the pointer and stays inside its box', async ($, on) => {
  world(on)
  await $.session.start(start)
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  const drawn = async () => (await ui.findAll({ type: 'Text', in: 'eye' })).map(t => t.text).join('')
  const first = await drawn()
  await ui.pointer({ type: 'move', x: 44, y: 2 })
  for (let i = 0; i < 80; i++) await ui.advance(70)
  expect(await drawn()).not.toBe(first)
  await ui.unmount()
})

test('asking the eye sends it the session and shows the answer', async ($, on) => {
  const asked: string[] = []
  world(on, asked)
  await $.session.start(start)
  await $.tool.call({ tool: 'Bash', command: 'npm test' })
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  await ui.input({ key: 'say-0', text: 'what is it doing?' })
  expect(asked[0]).toContain('Bash 1 (1 failed)')
  expect(asked[0]).toContain('/a/main.ts x1')
  expect(asked[0]).toContain('what is it doing?')
  expect(await ui.find({ type: 'Text', text: 'It is stuck on tests. Again.' })).toBeDefined()
  expect(await ui.find({ type: 'Input', key: 'say-1' })).toBeDefined()
  await ui.unmount()
})

test('told to pass it on, it sends the words to Claude and shows the reply', async ($, on) => {
  const asked: string[] = []
  const sent: string[] = []
  world(on, asked, sent)
  await $.session.start(start)
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  await ui.press({ key: 'to-claude' })
  await ui.input({ key: 'say-0', text: 'fix the bug' })
  expect(sent).toEqual(['fix the bug'])
  expect(asked).toHaveLength(0)
  await $.turn.complete({ answer: 'Fixed.', durationMs: 61000, isAborted: false, turnId: 't', reason: 'answer' })
  expect(await ui.find({ type: 'Text', text: 'Claude: Fixed.' })).toBeDefined()
  await ui.unmount()
})

test('tools and files are counted, also from before it was opened', async ($, on) => {
  world(on)
  await $.session.start(start)
  await $.tool.call({ tool: 'Edit', file_path: '/a/main.ts', old_string: 'a', new_string: 'b' })
  await $.tool.call({ tool: 'Bash', command: 'npm test' })
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  await ui.press({ key: 'tab-tools' })
  expect(await ui.find({ type: 'Text', text: '1 of 3 failed' })).toBeDefined()
  await ui.press({ key: 'tab-files' })
  expect(await ui.find({ type: 'Text', text: '2 edits' })).toBeDefined()
  await ui.unmount()
})

test('without a voice it says so and turns the voice off', async ($, on) => {
  world(on)
  await $.session.start(start)
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  await ui.press({ key: 'voice' })
  await ui.input({ key: 'say-0', text: 'hi' })
  expect(await ui.find({ type: 'Text', text: /No voice on the machine/ })).toBeDefined()
  expect(await ui.find({ type: 'Button', key: 'voice', text: 'Voice off' })).toBeDefined()
  await ui.unmount()
})

test('phones and editors get a still picture of the eye', async ($, on) => {
  world(on)
  await $.session.start(start)
  for (const surface of ['mobile', 'vscode'] as const) {
    const ui = await $.ui.mount({ ...pane(), surface })
    expect(String((await ui.find({ type: 'Svg' }))?.props.source)).toContain('<text')
    await ui.unmount()
  }
})

test('/eye says honestly when the app shows no pane, and still gives the facts', async ($, on) => {
  world(on)
  await $.session.start(start)
  const said = $.command.run({ command: 'eye', args: '' } as never)
  for (let i = 0; i < 12; i++) await clock.advance(250)
  const text = String((await said as { text?: string }).text)
  expect(text).toContain('does not show')
  expect(text).toContain('150k of 200k')
})

test('a waiting command is explained in plain words, and goes away once answered', async ($, on) => {
  let free = () => {}
  on('tool.call', { tool: 'PowerShell' } as never, () => new Promise(r => { free = () => r({ result: {} } as never) }) as never)
  world(on, [], [], 'DANGER: It deletes the whole folder for good.')
  await $.session.start(start)
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  const run = $.tool.call({ tool: 'PowerShell', command: 'Remove-Item x -Recurse' } as never)
  await clock.advance(1)
  await $.session.state({ status: 'waiting', waitingFor: 'permission prompt' } as never)
  await clock.advance(1)
  expect(await ui.find({ type: 'Text', text: 'It deletes the whole folder for good.' })).toBeDefined()
  expect(await ui.find({ type: 'Text', text: 'Careful with this one' })).toBeDefined()
  free()
  await run
  await $.session.state({ status: 'busy' } as never)
  expect(await ui.find({ type: 'Text', text: 'Careful with this one' })).toBeUndefined()
  await ui.unmount()
})

test('tasks go to Claude one after another', async ($, on) => {
  const sent: string[] = []
  world(on, [], sent)
  await $.session.start(start)
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  await ui.press({ key: 'tab-tasks' })
  await ui.input({ key: 'task-0', text: 'first thing' })
  await clock.advance(5)
  await ui.input({ key: 'task-1', text: 'second thing' })
  await ui.press({ key: 'all' })
  expect(sent).toEqual(['first thing'])
  await $.turn.complete({ answer: 'done', reason: 'answer', durationMs: 5 } as never)
  await clock.advance(2000)
  expect(sent).toEqual(['first thing', 'second thing'])
  await ui.press({ key: 'tab-scope' })
  const seen = async () => (await ui.findAll({ type: 'Text', in: 'scope' })).map(t => t.text).join('')
  const first = await seen()
  expect(first).toContain('@')
  await ui.advance(600)
  expect(await seen()).not.toBe(first)
  await ui.unmount()
})

test('it learns where it is on the screen and looks at the cursor anywhere', () => {
  const win = { x: 100, y: 50, w: 1400, h: 900 }
  const at = (u: number, v: number) => ({ x: 1050 + u * 420, y: 120 + v * 260 })
  let p = START
  for (const [u, v] of [[0.1, 0.1], [0.4, 0.5], [0.9, 0.9]] as const) p = learn(p, { x: u, y: v }, at(u, v), win)
  expect(Math.round(p.w)).toBe(420)
  expect(Math.round(p.h)).toBe(260)
  expect(Math.round(win.x + win.w - p.dx)).toBe(1260)
  expect(Math.abs(aim(p, { x: 1260, y: 250 }, win).x)).toBeLessThan(0.01)
  expect(aim(p, { x: 0, y: 250 }, win).x).toBeLessThan(-0.45)
  expect(runsOut(60, 5 * 3600e3, 5 * 3600e3, 2.5 * 3600e3)).toBeLessThan(5 * 3600e3)
  expect(runsOut(20, 5 * 3600e3, 5 * 3600e3, 2.5 * 3600e3)).toBe(null)
})

test('with AXON running it looks at the cursor wherever it is on the screen', async ($, on) => {
  let x = 0
  const urls: string[] = []
  on('env.get', (_, e) => ({ value: e.name === 'USERPROFILE' ? 'C:/Users/me' : undefined }) as never)
  on('fs.read', () => ({ value: JSON.stringify({ port: 4567, key: 'a'.repeat(48) }) }) as never)
  on('http.fetch', (_, e) => {
    urls.push(e.url)
    return { value: { status: 200, ok: true, headers: {}, text: JSON.stringify({ x, y: 300, win: { x: 200, y: 0, w: 1400, h: 900 } }) } } as never
  })
  world(on)
  await $.session.start(start)
  const ui = await $.ui.mount({ ...pane(), surface: 'desktop' })
  await clock.advance(9000)
  const drawn = async () => (await ui.findAll({ type: 'Text', in: 'eye' })).map(t => t.text).join('')
  const settle = async () => {
    for (let i = 0; i < 40; i++) await ui.advance(35)
    return drawn()
  }
  const left = await settle()
  x = 1900
  const right = await settle()
  expect(urls[0]).toBe(`http://127.0.0.1:4567/gaze?k=${'a'.repeat(48)}`)
  expect(urls.length).toBeGreaterThan(5)
  expect(left).not.toBe(right)
  await ui.unmount()
})
