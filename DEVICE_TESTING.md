# Device testing checklist

Target devices:

- Samsung Galaxy S20 (SM-G986B), Android 13.
- Samsung Galaxy Tab A7 (SM-T505N); record its actual Android version before testing.

## Install and enable capture

1. Download the debug APK from a successful GitHub Actions run.
2. Install on both devices and open Odin once.
3. Enable **Odin Chat capture** in Android Settings → Accessibility → Installed apps/services. Exact menu labels vary by One UI version.
4. Confirm the Android Accessibility button is available.
5. Do not enable unrelated accessibility permissions.

## Capture and scope tests

1. Open a non-sensitive test conversation in the official ChatGPT Android app.
2. Scroll to the text you want to transfer so it is exposed in the current accessibility tree.
3. Press Android's Accessibility button.
4. Confirm Odin opens with the captured text in its editable review field.
5. Edit the text and confirm the edited version is the one copied/shared.
6. Open another app and press the same Accessibility button. Odin must not capture that app's text.
7. In ChatGPT, verify capture does not occur merely from scrolling, typing, switching apps, or receiving a notification.
8. Verify a blank capture leaves no text to copy/share.

## Phone-to-tablet handoff

1. On the S20, capture and review a harmless test message.
2. Tap **Send to other device**.
3. Choose Android Quick Share (or another trusted Android sharing target) and select the Tab A7.
4. On the tablet, choose Odin to receive the shared text.
5. Review the received text and tap **Copy reviewed text**.
6. Open the intended ChatGPT conversation on the tablet and paste manually.
7. Verify the destination conversation and message content. The user must press Send.

## Tablet-to-phone handoff

Repeat the same steps in reverse.

## Safety checks

- Cancel the Android share sheet; do not report this as a completed transfer.
- Odin must never send messages automatically.
- Confirm existing ChatGPT composer drafts remain untouched; this version does not manipulate the ChatGPT composer.
- Clear Odin's preview after each test.
- Disable the Accessibility Service when not using capture.

## Known limitations

- Capture is limited to text exposed in the active ChatGPT accessibility tree and may include UI labels.
- This is not a complete conversation export.
- Odin does not identify destination chat titles, manipulate the ChatGPT composer, or verify delivery.
- The user must manually verify the destination, paste, and send.
- A physical-device test is required before relying on this workflow.
