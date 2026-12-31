# AXON eye

A living eye in a pane beside the chat in Claude Code. It opens by itself in every session, reads along while Claude works, and turns red when Claude waits for you. While AXON runs on the same computer it follows the cursor across the whole screen; without AXON, only inside the pane. It learns its exact place on the screen the first time you move the pointer over it.

- **Talk to it.** Type under the eye. With `Eye` selected, a small model (Haiku) answers from what happened in this session: the last 24 messages, tool calls, files, usage. With `Claude` selected, your words go to the chat as a normal request, and the start of the answer also shows in the pane.
- **Know what you allow.** When Claude waits for your permission, the pane says in plain words what the command does and how risky it is. It only explains; you still decide in the chat.
- **Tasks.** Collect things to do, give Claude one or all of them in a row, and keep sentences you use often. They stay for later sessions.
- **See the session.** Now: context, usage limits and when they run out at this pace, model, age, estimated cost, agents. Context: what fills it. Tools: calls and failures. Files: what the edit tools changed. Scope: a turning globe and running bytes, only to look at.
- `/eye` opens it, says which app shows it (or why none does) and lists the main figures in the chat. `/eye why is this slow` asks it from the chat, so it also works where no pane is shown.
- The moving eye runs in the desktop app and the terminal. Phones and VS Code get a still picture that changes with the mood.

A pane cannot use the microphone. To speak, click the field and use your system's dictation (Windows: Win+H). `Voice` reads answers aloud where the machine that runs the session has a voice.

Every question to the eye, and every explained permission, is a small model call on your own account.

## Install it on your computer

If you use AXON, there is nothing to do: it installs and updates the eye at every start (`/pane off` in AXON removes it). Without AXON:

1. Download this repository as a ZIP, unpack it, and double-click `axon-eye/INSTALL-EYE.bat` (Windows). It copies the eye to `.claude\skills\axon-eye` in your user folder. On a Mac or Linux, copy the folder to `~/.claude/skills/axon-eye`.
2. Close Claude completely, open it again, and start a **new local** session in the Code tab.
3. Type `/eye`.

Cloud sessions do not load what is installed on your computer, and Claude does not draw such panes in every cloud session. AXON's own side panel covers those: it sits beside the Claude window whatever is open in it.
