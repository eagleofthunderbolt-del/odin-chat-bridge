# Device testing checklist

Target devices:

- Samsung Galaxy S20 (SM-G986B), Android 13.
- Samsung Galaxy Tab A7 (SM-T505N); record its actual Android version before testing.

## Install

1. Download the debug APK from a successful GitHub Actions run.
2. Install on both devices.
3. Open Odin once on each device.
4. On each device, enable **Odin Chat capture** in Android Settings → Accessibility → Installed apps/services. Exact menu labels vary by One UI version.
5. Confirm the Android Accessibility button is available. Do not enable unrelated accessibility permissions.

## Capture test

1. Open a non-sensitive test conversation in ChatGPT.
2. Scroll to the messages you want to transfer so they are visible.
3. Press Odin's system Accessibility button.
4. Confirm the visible text appears in Odin's review screen.
5. Verify no capture occurs merely from scrolling, typing, switching apps, or receiving a notification.

## Phone-to-tablet transfer

1. On the S20, capture and review a harmless test message.
2. Tap **Send to other device**.
3. Choose Android Quick Share (or another trusted Android sharing target) and select the Tab A7.
4. On the tablet, choose Odin to receive the shared text.
5. Review the received text, then tap **Copy reviewed text**.
6. Open the intended ChatGPT conversation on the tablet and paste manually.
7. Verify the destination conversation before sending. The user must press Send.

## Tablet-to-phone transfer

Repeat the same steps in reverse.

## Safety checks

- Empty previews must not enable copy or share.
- Cancel the Android share sheet; no delivery confirmation should be shown.
- Odin must not send messages automatically.
- Confirm existing ChatGPT composer drafts remain untouched; this MVP does not manipulate the ChatGPT composer.
- Clear Odin's preview after each test.
- Disable the Accessibility Service when not using capture.

## Known limitations

- Only text exposed in the currently visible ChatGPT accessibility tree can be captured. This is not a complete conversation export.
- Android share targets and Quick Share availability depend on device software and nearby-device settings.
- Odin does not currently identify ChatGPT conversation titles or verify a destination chat. The user must manually open and verify the correct conversation.
- The receiver shows shared text in Odin. The user copies and pastes it into ChatGPT and sends it manually.
- A real-device test is required before relying on this workflow.
