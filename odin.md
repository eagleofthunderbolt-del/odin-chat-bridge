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

## Work session: 2026-12-11

### Intent
Complete the existing Chat Bridge MVP, fix all CI-proven blockers, strengthen the capture and review flow, expand safety tests, and make documentation match actual behavior.

### Starting evidence
- Initial source baseline: `666587b784015bea9263f6c2c0786ced41917f0b`.
- The original CI run `48780078969` failed at Android resource merging because the accessibility description contained an apostrophe in an unquoted Android string.
- The resource quoting fix in commit `81ce666a92f308f58d3f87953764d2331212e7ac` cleared resource merging.
- Follow-up CI run `48794000115` then failed at Kotlin compilation. Its job log identifies the exact error: `ChatCaptureAccessibilityService.kt:25:5 'onAccessibilityButtonClicked' overrides nothing`. The prior callback signature was invalid for the compile SDK. This was a second independent blocker.

### Changes made
- Added project rules and this evidence log.
- Corrected Android string quoting.
- Replaced the invalid no-argument Accessibility-button callback with the display-ID callback.
- Restricted capture to the active window belonging to `com.openai.chatgpt`; other active apps fail closed.
- Bounded accessibility-tree traversal by 600 nodes, depth 40, and 20,000 output characters; ignores accessibility event payloads and recycles node objects.
- Made the review field editable and ensured copy/share use the reviewed text, not the original captured string.
- Sanitized incoming text by removing NUL characters and enforcing the character limit.
- Expanded state-machine tests for blank destination labels, failed-transfer restart, explicit uncertain-outcome resolution, and empty review.
- Rewrote README and device checklist to state supported behavior and limitations accurately.
- No automated composer manipulation, autonomous monitoring, or automatic sending was added; these are not safely supportable by the current app architecture and are outside the verified MVP.

### Commits from this work session
- `e01dcf55d5a2ee53039fcc2477383ad8e2b01094`: add project log.
- `81ce666a92f308f58d3f87953764d2331212e7ac`: quote Android string resource.
- `491aeb7aa33f2f2cf281e43310a4a480eab34441`: update evidence log.
- `540d9db02e599554178c64ceca3354c9c33bac20`: editable review and input sanitization.
- `c0b8aafed8b12cba33c5c1a74d84995f350bdd4a`: callback compile fix and bounded, app-scoped capture.
- `011147bee7f3155ba912914fe232548cd6e97de1`: expand transfer state tests.
- Documentation and final verification updates pending.

### Verification status
- Resource merge passed in CI run `48794000115`.
- Kotlin compilation failed in that run due to the callback signature described above.
- The callback fix and subsequent app/test changes have not yet been verified by CI.
- No physical-device test was run in this session.
- Do not claim a successful APK until a fresh CI run completes both JVM tests and debug APK assembly.

### Remaining limitations
- Destination conversation identity is not programmatically verified.
- ChatGPT composer interaction and delivery verification are not implemented in the app UI.
- The transfer coordinator is a tested model but is not yet wired into the manual UI.
- Device compatibility on the Galaxy S20 and Galaxy Tab A7 remains unverified.
- The app is a manual share/copy/paste handoff, not an autonomous background monitor.
