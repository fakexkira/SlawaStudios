# AXON

Something made of characters lives in your terminals. It watches your cursor, speaks with its own voice, and does your work through Claude.

![AXON](docs/axon.png)

## Start

You need [Node.js 22 or newer](https://nodejs.org) and a Claude account.

| | |
|---|---|
| Windows 10 / 11 | double-click `AXON.bat` |
| macOS | `sh axon.sh` (uses Terminal.app) |
| Linux | `sh axon.sh` (best with `xterm`: `sudo apt install xterm`) |

The first start installs its parts. Two terminals open: an **eye**, and the **control** terminal. If Claude is not signed in yet, type `/login`. For voice, type `/voice install` once (about 640 MB; it then runs on your computer, not in the cloud).

If nothing opens, the start window stays and shows why. The same text is in `axon.log` in the folder `.axon` in your home folder.

## The side panel

![The side panel](docs/panel.png)

On Windows it attaches itself to the Claude app: beside the window if there is room, else over its right edge, in every chat and every tab, because it belongs to the window and not to a conversation. **Make room** makes the Claude window narrower so both fit; **Fold** leaves only the eye. It hides when you minimise or close Claude. Without the Claude app it stands at the right edge of the screen. It is drawn by Microsoft Edge or Google Chrome.

| Tab | What is in it |
|---|---|
| Now | commands waiting for your yes, explained in plain words; the running Claude Code session; when your plan limits run out at this pace |
| Tasks | things to do, one by one or all in a row; ready-made prompts |
| AXON | eyes, colour, mind, voice, focus and effects |
| Scope | instruments to look at, moved by your cursor, sound and processor |
| Play | get to the exit while the eye is shut |

It can only see Claude Code sessions that run on this computer. Normal chats and cloud sessions leave nothing here to read. It explains commands but cannot press Allow in the Claude app; for AXON's own work the buttons are in the panel. Each explanation is one small Haiku call on your account, at most 60 an hour.

`/panel off` closes it, `/panel on` brings it back. With the panel open, `/eyes 0` removes the eyes from the desktop.

AXON also puts the eye into Claude's own side panel, in every new Code session on this computer. It copies the folder `axon-eye` to `.claude\skills\axon-eye` in your user folder and keeps it up to date. `/pane off` removes it. Cloud sessions and normal chats cannot show it there; the panel above covers those.

## Use

**Write** in the control terminal, or **talk**: hold the button there (or click it, speak, click again; `Ctrl+T` does the same). The answer opens in a new terminal, as text and voice. Every file it reads or writes and every command it runs opens its own terminal. It asks first; answer `y`, `a` (yes to everything in this task) or `n`. `Esc` stops it.

It picks the model itself: Haiku 5.5 for small questions, Sonnet 5.6 for middling work, Opus 5.6 with specialist agents for projects. `/mind opus` overrules it.

| Type | What happens |
|---|---|
| `/eyes 3` | more eyes. Drag them near each other: a nerve grows between them and each carries the other in its pupil |
| `/focus write my essay for 50m` | it notices when you drift to something else, turns red and says so |
| `/night 23:30 <task>` or `/night <task>` | works at that time, or once you have been away for ten minutes; the report opens when you return |
| `/wake on` | answers to "Hey Axon" without a click |
| `/clip`, or double-click an eye | explains what you just copied |
| `/mic` | lists the microphones and chooses one |
| `/see <question>` | takes one look at your screen |
| `/startup on` | starts with your computer |
| `/tone auto\|ash\|bone\|slate\|ember\|blood` | grey, strange white, dark grey, dark orange, blood red. `auto` follows what it is doing |
| `/help` | everything else |

Each eye has its own size and shape. They draw fifty pictures a second; when the computer is busy they drop detail before they drop pictures. It talks like a slightly annoyed person, jokes, and now and then tells a harmless fib about itself. It is told never to fib about facts, its work, files, safety or anything you might act on, and to own up when you ask seriously.

Clicking an eye annoys it. It remembers how you treat it: anger fades in hours, warmth in days. Right-click an eye to bring back the control terminal. With music playing, the pupil follows the beat (Windows and Linux). New files in Downloads are noticed; it offers to sort or summarise them.

## What it sees

- **Cursor position, idle time, loudness, the name of the app in front**: used on this computer. The app name goes to Claude with your requests and for `/focus`; turn that off with `/notices off`. No keystrokes, no window titles.
- **Clipboard**: only when you double-click or type `/clip`. Things that look like a password are refused.
- **Screen**: one picture, only with `/see`.
- **Microphone**: only while the button is lit. With `/wake on` it stays open, and the control terminal says so. Speech becomes text on this computer.
- **Downloads**: file names only, until you say "read".
- **`/night` with "yes"** may change files and run any command while nobody watches. With "no", such steps are refused and noted in the report.

- **Claude Code sessions on this computer**: the panel reads their log files to show what they do. Only a waiting command goes to Claude, to be explained.

Settings, memory and reports are in `~/.axon`.

## Inside

`axon.mjs` starts `src/core/hub.mjs`, a process without a window that holds the brain (Claude Agent SDK), the senses and the voice. The side panel is `src/panel`: a small local web page with a secret key, shown in its own browser window. Each terminal is its own small program in `src/windows`, joined to the hub over a local connection with a secret token. `src/eye/field.js` computes the eye, every character, 25 times a second. While it is idle, the lids are written with that file's own source code; while it works, with whatever it is working on. `npm test` runs the checks.
