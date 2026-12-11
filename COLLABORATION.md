# ODIN Collaboration Log

This file is the single location for ODIN development collaboration logs and handoff notes.

## Standing collaboration rule

**From 2026-12-11 onward, put all ODIN work logs, progress updates, decisions, test results, blockers, and handoff notes in this file.** Do not scatter development logs across README files, feature specifications, or chat messages. Keep technical specifications in their appropriate documentation files; record only a concise log entry here and link to those files.

## 2026-12-11 — Signal vs. Noise

- Added `docs/SIGNAL_VS_NOISE.md`, defining ODIN's proposed signal-detection and noise-filtering intelligence layer.
- Established categories: Signal, Action, Decision, Change, Deadline, Risk, Noise, and Uncertain.
- Defined an explainable ranking model using relevance, novelty, urgency, freshness, user priority, and duplication penalty. Confidence remains a separate visible measure.
- Required source evidence and provenance for every surfaced item; conflicting claims must remain visible rather than being silently merged.
- Specified an MVP path: deterministic Kotlin classifier/ranker, unit tests, local Signal Inbox, then integration with explicitly user-provided or authorized captured content.
- Safety boundary: this specification does not authorize background reading of ChatGPT, unrestricted notification/accessibility monitoring, automatic sending, or external actions.
- Status: specification committed; classifier, ranking engine, UI, and integration are not yet implemented.
- Reference: `docs/SIGNAL_VS_NOISE.md`.

## 2026-12-11 — Local Signal Inbox MVP

- Implemented deterministic, on-device signal classification for content deliberately shared or captured into ODIN.
- Added categories for Action, Decision, Deadline, Change, Risk, Reference, Noise, and Uncertain, with explainable reason, separate confidence, and a simple priority score.
- Preserved each original evidence line, source label, capture timestamp, and stable candidate ID.
- Added a local-only inbox store with pin and dismiss controls; no network upload or background ChatGPT screen reading.
- Integrated analysis into the existing explicit capture/share entry path and added a Signal Inbox screen.
- Added unit tests for risk/deadline ranking, exact duplicate removal, uncertain classification, and UI-noise detection.
- Safety boundary unchanged: this does not monitor ChatGPT in the background, infer hidden app state, press Send, or perform external actions.
- Status: implementation committed; Android CI validation pending.
- Reference: `docs/SIGNAL_VS_NOISE.md`.
