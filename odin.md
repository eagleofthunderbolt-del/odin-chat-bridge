# ODIN Chat Bridge Project Log

## Project identity
- Repository: `eagleofthunderbolt-del/odin-chat-bridge`
- Default branch: `main`
- Purpose: user-controlled, on-device transfer of selected visible text between ChatGPT conversations on Android.
- This project is separate from `hermes-bridge-diagnostic`.

## Rules
- Read this file before making repository changes.
- Update this file after each work session with intent, exact changes, evidence, tests, and remaining limitations.
- Never claim a build, test, device behavior, or transfer succeeded without recorded evidence.
- Keep transfers user-initiated; require review and explicit user send confirmation.
- Fail closed when visible content or destination identity is uncertain.
- Do not collect accessibility event content continuously or upload conversation content.
- Do not modify the separate Hermes repository.

## Current baseline (2026-12-11)
- Starting commit: `666587b784015bea9263f6c2c0786ced41917f0b`.
- Kotlin Android project scaffold exists, with a manual Accessibility-button capture path, review screen, Android share receiver, transfer state machine, JVM unit tests, and GitHub Actions workflow.
- Current app flow is a manual share/copy/paste handoff. It does not identify destination chats, automate the ChatGPT composer, or verify delivery.
- No `odin.md` existed in the repository at the start of this session; this file was added as the project log in commit `e01dcf55d5a2ee53039fcc2477383ad8e2b01094`.

## Work session: 2026-12-11
### Intent
Complete the existing repository by auditing its implementation and CI evidence, then fix verified blockers without inventing device-level capability.

### Inspection and evidence
- Read `README.md`, `DEVICE_TESTING.md`, Gradle configuration, manifest, main activity, accessibility service/configuration, transfer coordinator/state, tests, and CI workflow.
- Inspected GitHub Actions run `48780078969` at commit `666587b784015bea9263f6c2c0786ced41917f0b`.
- The job log proves CI failed during `:app:mergeDebugResources`: AAPT reported an invalid unicode escape while flattening `accessibility_service_description` from `app/src/main/res/values/strings.xml`. Unit tests and APK assembly did not run because resource merging failed.
- The offending resource contained an apostrophe in an unquoted Android string. It is now enclosed in double quotes so the apostrophe is parsed as literal text.
- The follow-up CI run `48794000115` was created for commit `81ce666a92f308f58d3f87953764d2331212e7ac`. Its status was still `queued` at the time of this log update; no successful build or tests are claimed.

### Changes made
- Added this `odin.md` project log and working rules (commit `e01dcf55d5a2ee53039fcc2477383ad8e2b01094`).
- Fixed Android string quoting in `app/src/main/res/values/strings.xml` (commit `81ce666a92f308f58d3f87953764d2331212e7ac`).
- No application behavior or transfer automation was changed in this pass.

### Verification
- Evidence-backed diagnosis: CI run `48780078969` job `149965907430`; the exact failing task and resource are in its downloaded job log.
- Follow-up CI run `48794000115` was queued, not yet verified complete.
- No physical-device test was run by this session.

### Remaining known limitations
- Real-device tests on the Galaxy S20 and Galaxy Tab A7 have not been evidenced in this repository.
- Destination chat recognition, composer manipulation, and delivery verification are not implemented in the Android UI.
- The transfer coordinator models future states, but the current UI does not yet drive the full state machine.
- The MVP remains manual copy/share/paste; do not describe it as an autonomous or background ChatGPT monitor.
