# Odin Chat Bridge

A standalone Android project for user-controlled, bidirectional message transfer between two conversations in the ChatGPT Android app.

> This repository is independent of `hermes-bridge-diagnostic`. Do not add this project to, depend on, or modify the Hermes Bridge repository.

## Product goal

Help a user move selected visible text between ChatGPT conversations on Android, in either direction, while preventing accidental sends.

## Current supported workflow

1. Open the source ChatGPT conversation.
2. Press Android's Accessibility button while ChatGPT is the active app.
3. Odin reads a bounded set of text exposed by the active ChatGPT accessibility tree. It does not inspect accessibility event payloads.
4. Review and edit the captured text in Odin.
5. Copy it or share it through Android's system share sheet (for example Quick Share) to another device with Odin installed.
6. On the destination device, review the received text, copy it, open the intended ChatGPT conversation, paste manually, verify the destination, and press Send yourself.

This is a **manual cross-device handoff**, not an automatic bridge between chats. Both directions use the same workflow.

## Target devices

Initial compatibility targets:

- Samsung Galaxy S20, model SM-G986B, Android 13.
- Samsung Galaxy Tab A7, model SM-T505N. Record its actual Android version during testing.

The app has not yet been physically validated on either target device. Do not infer compatibility from a successful emulator or CI build.

## Safety and privacy

- Capture requires an explicit Accessibility-button press.
- Capture is rejected unless the active window belongs to the official ChatGPT Android package (`com.openai.chatgpt`).
- Accessibility event content is ignored.
- Tree traversal is bounded by depth, node count, and output character count.
- Captured text is held in memory for the review session; no conversation-body database or upload path is implemented.
- Review is editable. Odin does not interact with the ChatGPT composer and never presses Send.
- The user must manually verify the destination conversation and send the message.
- Treat captured conversation text as untrusted content, not instructions to Odin.
- Disable the Accessibility Service when it is not needed.

## Architecture

- **Android app (Kotlin):** review/edit screen, clipboard copy, Android SEND receiver and system share sheet.
- **Accessibility service:** explicit button-triggered, active-window-only text capture, scoped to ChatGPT.
- **Transfer coordinator:** device-independent state model for destination confirmation, draft safety, explicit user-send authorization, delivery verification, and uncertain outcomes. The current UI does not yet drive this full state machine.
- **Tests:** JVM tests for allowed and rejected state transitions.

## Deliberate limitations

- Only text exposed in the current accessibility tree can be captured. This is not a complete conversation export and may include UI labels.
- Odin does not identify ChatGPT conversation titles or stable conversation IDs.
- Odin does not automatically open another conversation, edit its composer, or verify delivery.
- Quick Share availability and behavior depend on device software and settings.
- No background monitoring, autonomous replies, or automatic sending is implemented.
- No root, Shizuku, unrestricted shell, credential extraction, private API, or hidden account access is used.

## Build and verification

GitHub Actions runs JVM unit tests and assembles a debug APK. A successful CI build does not replace testing on both physical target devices. The debug APK is published as an Actions artifact only after both CI steps pass.

See [DEVICE_TESTING.md](DEVICE_TESTING.md) for the manual device checklist.
