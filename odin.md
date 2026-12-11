# ODIN Chat Bridge Project Log

## Project identity
- Repository: `eagleofthunderbolt-del/odin-chat-bridge`
- Default branch: `main`
- Purpose: user-controlled transfer of selected visible text between ChatGPT conversations on Android.
- Separate from `hermes-bridge-diagnostic`.

## Rules
- Read this file before repository changes.
- Update it after each work session with intent, exact changes, evidence, tests, and remaining limitations.
- Never claim a build, test, device behavior, or transfer succeeded without recorded evidence.
- Keep capture and transfers user-initiated; require review and explicit user send confirmation.
- Fail closed when the active app or visible content is uncertain.
- Ignore accessibility event payloads and do not upload conversation content.
- Do not modify the separate Hermes repository.

## Work session: 2026-12-11

### Intent
Audit and complete the existing Chat Bridge MVP, resolve CI-proven blockers, strengthen the manual capture/review/handoff flow, expand safety tests, and align documentation with actual behavior.

### Evidence-driven findings
- Baseline commit: `666587b784015bea9263f6c2c0786ced41917f0b`.
- CI run `48780078969` proved the first build blocker: AAPT failed parsing the unquoted apostrophe in `accessibility_service_description`. The resource quote fix allowed resource merging to pass in later CI.
- CI run `48794000115` proved a second blocker: Kotlin compilation reported `onAccessibilityButtonClicked overrides nothing`.
- A follow-up attempt using a display-ID override also failed in run `48794371089`. Android's documented API uses `AccessibilityButtonController.registerAccessibilityButtonCallback`, not an override on `AccessibilityService`. The implementation now uses the documented controller callback. Android reference: https://developer.android.com/guide/topics/ui/accessibility/views/service#accessibility-button.

### Changes made
- Added this project log and explicit engineering/safety rules.
- Fixed Android string-resource quoting.
- Replaced invalid Accessibility-button method overrides with registration of `AccessibilityButtonController.AccessibilityButtonCallback` when the service connects; unregisters it when destroyed.
- Capture checks that the active window package is `com.openai.chatgpt`; other apps fail closed.
- Capture is triggered only by the user pressing the requested Android Accessibility button. Accessibility event payloads are ignored.
- Bounded tree traversal to 600 nodes, depth 40, and 20,000 output characters; node objects are recycled and unstable-tree exceptions fail closed.
- Made the review field editable; copy and share now use the reviewed text.
- Sanitized incoming text by removing NUL characters and limiting its length.
- Expanded state-machine tests for blank destination labels, failed-transfer restart, uncertain-outcome resolution, and empty review.
- Rewrote README and device checklist to describe the actual workflow and its limits.
- No automatic composer manipulation, automatic sending, background monitoring, or delivery-verification claim was added.

### Commits
- `e01dcf55d5a2ee53039fcc2477383ad8e2b01094`: project log and rules.
- `81ce666a92f308f58d3f87953764d2331212e7ac`: Android string quoting.
- `491aeb7aa33f2f2cf281e43310a4a480eab34441`: initial evidence update.
- `540d9db02e599554178c64ceca3354c9c33bac20`: editable review and input sanitization.
- `c0b8aafed8b12cba33c5c1a74d84995f350bdd4a`: app-scoped bounded capture; its callback override did not compile.
- `011147bee7f3155ba912914fe232548cd6e97de1`: expanded state-machine tests.
- `782d7263c6da4954f79be17c00b91fbd8df12b1a`: README workflow update.
- `9dfdde71b11b49759b79994eb4faaaaa2361cbf6`: device-test checklist update.
- `cc64c07e2975933e4f38edc6a62fbaef57f0a012`: replace invalid override with documented AccessibilityButtonController callback.
- This log update follows those commits.

### Verification status at log update
- Resource parsing/merging was confirmed to pass in CI run `48794000115`.
- The prior callback override was confirmed to fail compilation in CI run `48794371089`.
- CI run `48794594510`, for the controller-callback fix, was still running its unit-test step when last checked. No successful build or APK is claimed.
- No physical-device test was performed.
- A successful result requires JVM unit tests and debug APK assembly to pass in the same current-source workflow.


### Follow-up verification
- CI run `48794594510` on application commit `cc64c07e2975933e4f38edc6a62fbaef57f0a012` completed the `Run unit tests`, `Assemble debug APK`, and `Upload debug APK` steps successfully.
- GitHub Actions created artifact `odin-chat-bridge-debug`, artifact ID `16525914118`, size 823,938 bytes, SHA-256 `bf87689f8f049e267b8a95635eabf379a6efec276164c0208657b8185aa5265b`. It expires 2026-12-25.
- The workflow run was still completing its post-job cleanup when checked, but the test, APK assembly, and artifact upload steps had all succeeded.
- Commit `f5ee20e59b543998430762e551658f4812bca86b` changes only this project log after the verified application commit. A workflow for that documentation-only commit was queued.
- This verifies CI buildability, not runtime behavior on either physical Samsung device.

### Remaining limitations
- The current UI is a manual share/copy/paste handoff; the transfer coordinator is not yet wired into the UI.
- Destination conversation identity is not programmatically verified.
- ChatGPT composer manipulation and delivery verification are not implemented.
- Physical-device compatibility on Galaxy S20 and Galaxy Tab A7 is unverified.
- The app is not an autonomous background ChatGPT monitor.


## Work session: 2026-12-11 (guarded composer handoff)

### Intent
Implement the previously outstanding composer handoff and delivery-verification workflow without automating message submission or pretending the app can identify a ChatGPT conversation when the accessibility UI does not expose a stable identity.

### Changes made
- Added a 10-minute, app-private pending-draft handoff from Odin to the official ChatGPT app.
- Added an explicit Accessibility-button action that attempts insertion only when the active package is ChatGPT and the focused node is visible, enabled, editable, and empty.
- Existing composer content is never overwritten. A missing/unsafe target fails closed and leaves the draft pending until retry or expiry.
- Added cancellation and expiry handling for pending drafts.
- Added a user-attested delivery confirmation step. It is enabled only after insertion and requires the user to confirm they personally saw the sent message in the intended conversation.
- Expanded unit tests for the pure target-eligibility policy, including wrong app, unfocused/non-editable targets, non-empty drafts, disabled and invisible nodes.
- Updated README and physical-device test plan.

### Safety boundary and unresolved capability
- Odin does not press Send, submit the message, or automate chat selection.
- The user must visually choose and verify the destination conversation. Programmatic stable conversation identity is not established by the current ChatGPT accessibility tree; the app must not claim otherwise.
- Delivery verification is explicitly a user attestation, not an automated observation of a server receipt.
- This feature depends on ChatGPT exposing its composer as one focused editable accessibility node. It may fail closed on app versions or UI states that expose a different tree.

### Verification
- Source changes committed; CI for the latest commits must complete before build/test success is claimed.
- No physical-device tests have been performed in this session.


### Follow-up CI evidence
- CI run `48795196622` checked out commit `4671591474acba45244175699506e32d54710ff4`, which includes the guarded composer workflow, manual delivery confirmation, tests, and updated device instructions.
- The `Run unit tests`, `Assemble debug APK`, and `Upload debug APK` steps all completed successfully.
- Artifact: `odin-chat-bridge-debug`, ID `16525804776`, size 828,661 bytes, SHA-256 `d486daa962aa8d693aaf099a7f1aeff90c0bc8d3b2f984a76ebc65f11c21276f`; expires 2026-12-25.
- CI verifies compilation and JVM tests only. It does not prove that ChatGPT exposes a compatible focused composer on the S20 or Tab A7.
- Destination identity remains a deliberate manual visual check. Delivery confirmation is a user attestation after checking the sent message.


## Work session: 2026-12-11 (scope verification)

### Intent
Continue ODIN development while honoring the repository's requirement to read this log before changes. The active conversation goal was to improve the Android tablet harness and its ability to perform user-directed tablet actions.

### Inspection and evidence
- Read the current `odin.md` and `README.md` from the default branch before considering code changes.
- The only installed ODIN repository visible to the connected GitHub account is `eagleofthunderbolt-del/odin-chat-bridge`.
- Its documented purpose is a narrowly scoped, user-controlled transfer of selected visible ChatGPT text between Android devices. It is not the general ODIN tablet harness.
- README confirms the bridge already documents a phone/tablet share-sheet handoff, but explicitly does not provide general tablet control, background ChatGPT monitoring, or automated sending.
- No physical-device test evidence was available in this work session.

### Changes made
- No application source changes. The available repository does not match the requested tablet-harness scope; changing it to add unrelated device-control features would violate its documented project boundary and risk modifying the wrong project.
- Updated this log to record the scope check and why implementation was withheld.

### Verification
- Successfully fetched and read `odin.md` and `README.md` from the repository default branch.
- No code was changed, built, or tested. No runtime behavior is claimed.

### Required next input
- The correct main ODIN harness repository must be made available to the connected GitHub account or provided as an exact repository URL/name. Continue implementation there, beginning with its own `odin.md`.
