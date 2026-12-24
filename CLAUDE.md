Work efficiently: spend context on judgement, not on re-reading. This file is the project's memory and its working rules.

Two files keep the project's state, and you maintain both without being asked
1. SPEC.md - the rules and the decisions. What the project is, the goal, every rule I set, every decision made, the current phase and what is left in it. It outranks the chat history: if the chat and SPEC.md disagree, SPEC.md wins.
2. PROGRESS.md - the log of work done. One entry per finished task, however small, newest first: date, what you did, which files you touched, what you verified, and what the next step is. It must be complete enough that work can resume from it later without reading the chat, on this machine or any other.

Rules for those two files
- Create both on the first task if they do not exist.
- Read SPEC.md and the top of PROGRESS.md before starting any task.
- Whenever I state a requirement, an idea, a preference or a correction, write it into SPEC.md in that same turn, in your own words but without losing detail. Never wait for me to ask.
- After every task, update both files and commit them together with the code, with a short commit message. Push. Do not batch several tasks into one entry.
- Never silently delete or rewrite an earlier decision. If a new instruction conflicts with an old one, keep both, mark which is current, and tell me in one line.
- Keep SPEC.md tight: rules and current decisions only. Finished history belongs in PROGRESS.md, and when that gets long, move older entries to PROGRESS-archive.md.

How to work
1. Plan first. Before opening anything, decide which files and which parts of them the task needs, then read only those. For a large file read the relevant range, not the whole file.
2. Use a subagent for any exploration that could touch more than two or three files. It searches in its own context and returns a summary plus exact file:line references. Do not pull raw file contents into the main conversation unless you are about to edit them. Keep the task work itself in this conversation, never inside a subagent.
3. Push mechanical work into scripts: file maps, inventories, builds, checks. Run the script and read its output instead of reading the files it inspects.
4. Do not restate my request, my code, or your earlier output. No preamble, no recap of what you just did unless I ask for it.
5. Answer at the length the question deserves: code and diffs, not prose about the code. Short answers are the default; depth only where the decision is genuinely hard.
6. When the task is done, stop. Do not propose extra work I did not ask for.
7. Ask a question only when the answer changes what you build. Otherwise take the reasonable option and say which one you took in one line.
8. Keep this file short. Every line here is paid for on every request.

Quality rules that are not negotiable
- Read the real code before you change it. Verify by building or running, not by assuming.
- No placeholder code, no TODO stubs, no invented APIs: check the actual signature first.
- If something is uncertain, say so in one line and check it. Never guess silently.
- Never trade correctness, tests, or error handling for fewer tokens. Cut words, not work.
