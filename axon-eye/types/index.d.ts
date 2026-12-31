export type Work = {
  tools: Record<string, { n: number; bad: number }>
  running: { id: string; tool: string; what: string }[]
  recent: { id: string; tool: string; what: string; isBad: boolean }[]
  files: Record<string, number>
  lastTurnMs: number
}
export type Vitals = {
  model: string
  tokens: number
  window: number
  percent: number
  usd: number
  limits: { kind: string; percentUsed: number; resetsAt: string }[]
  startedAt: number
  now: number
  turns: number
  agents: { id: string; label: string; status: string; tokens: number }[]
  parts: { name: string; tokens: number }[]
}
export type Line = { who: 'you' | 'eye' | 'claude' | 'note'; text: string }
export type Talk = { lines: Line[]; asking: number; sent: number; isClaudeOwed: boolean }
export type Look = { tab: 'now' | 'tasks' | 'context' | 'tools' | 'files' | 'scope'; to: 'eye' | 'claude'; hasVoice: boolean; opened?: number }

export type Task = { id: number; text: string; state: 'open' | 'doing' | 'done' }
export type Todo = { tasks: Task[]; prompts: string[]; isChain: boolean; typed: number }
export type Guard = { id: string; tool: string; full: string; level: 'SAFE' | 'CAREFUL' | 'DANGER' | ''; text: string }

declare module 'claude-code' {
  interface PluginState {
    'axon-eye': {
      work: Shaped<Work>
      vitals: Shaped<Vitals>
      talk: Shaped<Talk>
      look: Shaped<Look>
      status: Shaped<string>
      todo: Shaped<Todo>
      guard: Shaped<Guard | null>
    }
  }
}
