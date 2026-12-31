# ARGUS

A living eye that sits on your desktop, follows what you do, and does your work through Claude.

![The eye as a human eye and as a serpent](docs/eyes.png)

It is two programs that talk to each other:

- **The eye**: a see-through, always-on-top window. Clicks pass through everything except the eye itself.
- **The Link**: a small console. Hold its button and speak, or type. Your request goes to Claude and the answer comes back in the Link, and out of the eye.

## Start it

1. Install [Node.js](https://nodejs.org) 22.12 or newer.
2. Windows: double-click `ARGUS.bat`. macOS and Linux: run `./argus.sh`. The first start downloads a few hundred MB.
3. Ask it something. If this computer is not signed in to Claude yet, press **Connect Claude** when it appears.
4. To speak with it: **Shape it → Get the voice pack** (342 MB, once). Speech recognition and its voice then run on your computer.

It uses your Claude account, so its answers count towards your Claude usage.

## Touching it

| Do this | It does this |
|---|---|
| Move the mouse | Follows you. Shaking the mouse annoys it |
| Click | Flinches |
| Press and hold | Squints and gets bloodshot |
| Drag | Moves it |
| Scroll | Resizes it |
| Double-click | Opens the Link |
| Right-click | Menu: forms, tones, effects, quit |
| Ctrl+Shift+Space | Starts and stops listening, from anywhere |
| Ctrl+Shift+E | Hides or shows it |

Leave for five minutes and it falls asleep. It startles when you return.

- **Tones:** crimson, bone, venom, abyss, amber, bruise
- **Forms:** human, serpent, goat, void, trinity, machine
- **Drawn as:** ascii, flesh, halftone, engraving, binary
- **Effects:** blink, glitch, bleed, distort, glow, dilate, stare, roll, flinch

You can also just tell it: "turn into a serpent and cry".

## Who answers

| Request | Model |
|---|---|
| Questions, chat, lookups | Haiku 5.5 |
| A contained job: a few files, a script, one document | Sonnet 5.6 |
| Building software, hard bugs, deep research | Opus 5.6, with specialist agents |

Clear cases are decided on your computer. Unclear ones cost one very small Haiku call. If Haiku finds it is out of its depth it hands the job upward. The **Mind** menu in the Link locks one model.

Specialists for bigger work: scout, researcher, architect, builder, detective, critic, artist.

## What it can see and do

- It reads the cursor position, how long you have been idle, and the **name** of the app in front. Never window titles, never keys.
- The app name goes to Claude together with your message. Turn that off under **Shape it → Notices**.
- It takes one picture of your screen only when you tick **Let it see my screen**, and only for that message.
- Your voice stays on your computer. Only the recognised words are sent.
- It asks before it writes files or runs a command that changes something. It works in the `ARGUS` folder in your home directory; you can choose another.
- Settings and the few facts it remembers are in `~/.argus`. Delete that folder and it forgets you.

Two settings loosen this: **File edits → allow there** also lets it move and delete files in its folder without asking, and **Extras** applies your own Claude Code permissions.

## Problems

- **Linux: "SUID sandbox" or namespace error.** Your system restricts Chromium's sandbox. Allow unprivileged user namespaces for Electron, or run `npx electron . --no-sandbox`.
- **Linux on Wayland:** following the cursor outside the window needs X11 or XWayland: `npx electron . --ozone-platform=x11`.
- **macOS:** allow the microphone and screen recording for Electron when asked.

## For developers

`npm test` runs the tests. `src/eye` is the eye, `src/link` the Link, `src/brain` routing and personality, `src/voice` speech, `src/shared` settings and the local connection between the two programs (loopback only, with a random token).

To change its character, edit `src/brain/persona.mjs`. To change which model does what, edit `src/brain/router.mjs`.
