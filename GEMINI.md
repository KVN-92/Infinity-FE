# Cross-Tool Synchronization Rules (Antigravity ↔ Google AI Studio)

Follow these standing rules in every session in this repository:

- **Session Start:** Always read `PROJECT_SYNC.md` at the repo root before planning, debugging, or modifying any files, treating the newest entries in `Recent Session Log` as the latest source of truth (including commits pushed from Google AI Studio).
- **No Duplicate Work:** Never re-implement features listed under `Completed Features` unless fixing a bug or explicitly asked to refactor.
- **Session End:** Before finishing any task that creates, modifies, or deletes code, update `PROJECT_SYNC.md` in the same session: prepend a concise bullet to `Recent Session Log` tagged `[Antigravity]` with the summary and modified file paths, and update `File Map`, `Completed Features`, and `Active Bugs & Next Queue`.
- **Log Hygiene & Secrets:** Keep `Recent Session Log` capped at a maximum of 15 entries (newest at the top), and never commit `debug.keystore` or any `*.keystore` binary files.
