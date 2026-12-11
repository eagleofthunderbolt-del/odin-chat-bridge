# Odin Chat Bridge

<p align="center">
  <img src="assets/brand/odin-horizontal.svg" alt="ODIN" width="520">
</p>

A standalone Android project for user-controlled, bidirectional transfer of selected visible text between ChatGPT conversations on Android.

> This repository is independent of `hermes-bridge-diagnostic`.

## Brand assets

The approved identity is **B — Execution Core**. Source SVGs and usage notes are in [assets/brand](assets/brand/BRAND.md).

## Supported workflow

1. Open the source ChatGPT conversation and press Android's Accessibility button.
2. Odin captures a bounded amount of visible text only from the official ChatGPT Android app.
3. Review and edit the text in Odin.
4. Tap **Prepare draft in ChatGPT**. Odin stores the draft locally for up to 10 minutes and opens ChatGPT.
5. In ChatGPT, manually choose and visually verify the intended destination conversation.
6. Focus its empty message composer, then press Android's Accessibility button.
7. Odin inserts text only if the active app is ChatGPT and the focused node is visible, enabled, editable, focused, and empty. If any check fails, Odin refuses to insert.
8. Review the inserted message and press Send yourself.
9. Return to Odin and use **Confirm sent message is visible** only after personally checking that the sent message appears in the intended conversation.

The same workflow works in the reverse direction between phone and tablet. For cross-device handoff, use **Send to other device** and Android's system share sheet; on the receiving device, review the shared text and use the prepare-draft workflow.

## Safety and privacy

- Capture and insertion each require a deliberate Accessibility-button press.
- Accessibility event payloads are ignored.
- Capture is scoped to `com.openai.chatgpt` and bounded by node count, depth, and character count.
- Drafts are stored only in app-private preferences and expire after 10 minutes.
- Insertion targets only one focused, enabled, visible, editable, empty node. Existing drafts are never overwritten.
- Odin never taps Send, submits a form, or sends a message automatically.
- The user chooses the destination conversation, visually verifies its identity, reviews the inserted message, and sends it.
- Delivery verification is a user attestation after checking the sent message, not an automated server-side receipt.
- No conversation content is uploaded or stored in a conversation database.

## Known limits

- Odin cannot reliably identify a ChatGPT conversation's stable ID or independently prove its title. The user must visually choose and verify the destination before focusing the composer.
- ChatGPT may change its accessibility tree. If the composer is not exposed as one focused, empty editable node, insertion fails closed. Manual copy/paste remains available.
- The Accessibility button may be unavailable or behave differently on particular Android/One UI versions.
- The app does not monitor ChatGPT in the background, read hidden account data, or automate sending.
- Physical compatibility on the Galaxy S20 (SM-G986B) and Galaxy Tab A7 (SM-T505N) remains to be tested.

## Background work

ODIN uses Android WorkManager plus a persistent local task store. Tasks have IDs, types, queued/running/retrying/completed/failed/cancelled states, timestamps and attempt counts. The worker executes supported task handlers sequentially, records progress, and uses exponential retry for transient failures. The initial registered handler expires abandoned prepared drafts after their ten-minute lifetime. WorkManager persists scheduled work across process death and device restarts; Android still controls execution timing and may defer work under battery or system restrictions. This does not monitor ChatGPT, read its screen in the background, or send messages. Those actions remain explicitly user-triggered.

## Architecture

- **MainActivity:** review/edit, prepare-draft handoff, copy/share, cancel, and user-attested delivery confirmation.
- **Accessibility service:** explicit user-triggered capture and guarded insertion into a focused empty ChatGPT composer.
- **DraftTargetPolicy:** pure fail-closed eligibility rule covered by JVM tests.
- **TransferCoordinator:** deterministic transfer state model with explicit send authorization and uncertain-outcome handling.

## Build and device testing

GitHub Actions runs JVM unit tests and assembles a debug APK. A CI pass does not replace testing on both physical target devices. Follow [DEVICE_TESTING.md](DEVICE_TESTING.md).


## Background notifications

ODIN can optionally show Android notifications when a supported background task completes or fails.
Enable **Background notifications** in the app to opt in. On Android 13 and newer, Android
will ask for notification permission; declining leaves notifications disabled. You can turn
the feature off from the same button. Notifications are generated locally by ODIN and do not
send captured chat content.

The operating system may delay scheduled work due to battery and background-execution rules.
Notifications report ODIN task outcomes only; they do not indicate whether a ChatGPT message
was sent or delivered.
