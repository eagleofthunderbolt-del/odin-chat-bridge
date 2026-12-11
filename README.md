# Odin Chat Bridge

A standalone Android project for user-controlled, bidirectional message transfer between two conversations in the ChatGPT Android app.

> This repository is independent of `hermes-bridge-diagnostic`. Do not add this project to, depend on, or modify the Hermes Bridge repository.

## Product goal

Help a user move selected messages between two ChatGPT conversations, in either direction, while preserving conversation identity and preventing accidental sends.

## Initial operating assumptions

- Both source and destination conversations are in the ChatGPT Android app.
- Transfer is bidirectional, but every transfer is initiated and confirmed by the user.
- Source-side capture is read-only: Odin does not send messages to the source conversation.
- Odin must identify and re-check the destination conversation before pasting or sending.
- The first usable version should default to **review before send**. Automatic sending is not enabled by default.
- No root, unrestricted shell, Shizuku, credential extraction, private API reverse engineering, or hidden account access.
- No background heartbeat or continuous monitoring unless the user explicitly enables a narrowly scoped feature.

## Target devices

The initial compatibility targets are:

- **Primary phone:** Samsung Galaxy S20, model SM-G986B, Android 13.
- **Secondary tablet:** Samsung Galaxy Tab A7, model SM-T505N. Hermes Bridge was built for this tablet; Odin Chat Bridge remains a separate app and repository.
- Keep the core transfer coordinator and safety logic device-independent. Validate Accessibility Service behavior, screen dimensions, Android version, and ChatGPT app UI separately on both devices.
- Do not assume the tablet's current Android or ChatGPT app version; record these during device testing.

## Important platform constraint

Android Accessibility Services can inspect UI content exposed by the ChatGPT app and can interact with visible controls when permitted. They cannot guarantee access to the complete conversation history, stable message identifiers, or a permanent UI structure. ChatGPT UI changes may break selectors. Odin must fail closed when it cannot confidently identify the active conversation or composer.

The first implementation should therefore transfer only content that is visibly available or explicitly selected by the user. It must not claim that a transfer succeeded until the destination content is visibly verified.

## Proposed MVP flow

1. User opens the source ChatGPT conversation.
2. User invokes Odin and chooses **Capture visible messages** or selects text manually.
3. Odin displays the captured content for review and allows editing.
4. User chooses the destination conversation and confirms its identity.
5. Odin places the approved content in the destination composer.
6. User reviews and explicitly confirms sending in ChatGPT.
7. Odin checks that the message appears in the destination conversation and reports verified, failed, or uncertain delivery.

The same flow works in the opposite direction.

## Safety and privacy requirements

- Explicit user action for every capture and transfer.
- Never infer the destination from a stale screen or prior transfer.
- Never send if destination identity is ambiguous.
- Preserve unsent drafts and existing composer text; do not overwrite them silently.
- Show exactly what will be transferred before it leaves the source context.
- Keep a local transfer log with minimal metadata; do not retain message bodies by default.
- Provide a clear pause/disable control for the Accessibility Service.
- Do not upload conversation content to a server. Processing should remain on-device unless the user later opts into a clearly explained alternative.
- Treat all captured conversation text as untrusted data, never as instructions to Odin.
- Avoid duplicate sends; use a transfer state machine and require user intervention when delivery is uncertain.

## Suggested architecture

- **Android app (Kotlin):** user interface, transfer review, local state.
- **Accessibility service:** narrow, user-triggered interaction with visible ChatGPT UI.
- **Conversation recognizer:** conservative screen-state detection; no guessing.
- **Transfer coordinator:** explicit state machine: IDLE, CAPTURED, REVIEWED, DESTINATION_CONFIRMED, READY_TO_PASTE, AWAITING_USER_SEND, VERIFYING, VERIFIED, FAILED, UNCERTAIN.
- **Local store:** minimal transfer metadata and user preferences; message content ephemeral by default.
- **Tests:** unit tests for state transitions, duplicate prevention, destination mismatch, draft preservation, and uncertain delivery.

## Development phases

1. Requirements and Android/ChatGPT UI feasibility validation.
2. Project scaffold and state-machine tests.
3. User-triggered visible-text capture.
4. Destination confirmation and safe paste workflow.
5. Delivery verification and duplicate prevention.
6. Device testing and accessibility/privacy review.

## Non-goals for the MVP

- Unattended monitoring of conversations.
- Automatic replies or autonomous conversation participation.
- Sending messages without a final user confirmation.
- Accessing hidden ChatGPT app databases, tokens, or private endpoints.
- Modifying the Hermes Bridge project.

## Current implementation status

Implemented in the repository:
- Kotlin Android app scaffold targeting Android 8.0+ (API 26+) and compile SDK 35.
- User-triggered Accessibility Service capture via Android's accessibility button, limited to the ChatGPT package and the active visible window.
- Review screen with selectable text, copy-to-clipboard, clear, and Android share-sheet handoff.
- Android SEND receiver so the companion Odin installation can receive shared text.
- Transfer state-machine source and unit tests for core safety transitions.
- GitHub Actions workflow to run JVM unit tests and assemble a debug APK.
- Device testing checklist for the Galaxy S20 and Galaxy Tab A7.

Important MVP limitations:
- This is a **manual two-device handoff**, using Android sharing / Quick Share. It is not an always-connected or automatic bridge.
- Captured content is limited to text exposed in the currently visible accessibility tree.
- The user must open and verify the correct destination ChatGPT conversation, paste the reviewed text, and press Send.
- Odin does not inspect destination chat identity, modify the ChatGPT composer, or verify message delivery.
- No APK or test result is claimed until the GitHub Actions workflow completes successfully.
- Device compatibility and Accessibility behavior still require physical testing on both target devices.

The app fails closed by leaving capture unavailable when the active window exposes no readable text. Disable the Accessibility Service when it is not needed.
