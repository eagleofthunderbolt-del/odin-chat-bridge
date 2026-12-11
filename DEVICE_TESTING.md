# Device testing checklist

Target devices:
- Samsung Galaxy S20 (SM-G986B), Android 13.
- Samsung Galaxy Tab A7 (SM-T505N); record its actual Android version.

## Install and enable
1. Install the debug APK from a successful GitHub Actions run.
2. Open Odin once.
3. Enable **Odin Chat capture** in Android Settings → Accessibility → Installed apps/services.
4. Enable the Android Accessibility button if the device offers it.

## Capture
1. Open a harmless test conversation in the official ChatGPT app.
2. Press Android's Accessibility button.
3. Confirm Odin opens with visible text in the editable review field.
4. Open another app and press the button. Odin must not capture that app's content.
5. Confirm scrolling, typing, and notifications do not trigger capture.

## Prepare and insert a draft
1. In Odin, edit the captured text and tap **Prepare draft in ChatGPT**.
2. In ChatGPT, manually open the intended destination conversation and visually verify its title/context.
3. Focus the empty message composer. Do not use a composer containing an existing draft.
4. Press Android's Accessibility button.
5. Confirm the text is inserted and no send action occurs.
6. Test rejection cases: another app active, no focused field, non-editable field, and composer containing text. Odin must refuse insertion and preserve existing content.
7. Wait more than 10 minutes before triggering insertion. Odin must expire and clear the pending draft.

## User send and verification
1. Review the inserted draft in the intended conversation.
2. Press Send manually.
3. Confirm the message is visibly present in that conversation.
4. Return to Odin and tap **Confirm sent message is visible**.
5. Do not confirm if the message is absent, the destination is uncertain, or sending was cancelled.

## Cross-device transfer
Repeat capture, review, share-sheet transfer, draft preparation, and manual verification in both directions between the S20 and Tab A7.

## Safety checks
- Odin must never press Send or overwrite a non-empty composer.
- Cancelled or failed operations must not be reported as delivered.
- Cancel a prepared draft from Odin if it is no longer needed.
- Clear the preview and disable the Accessibility service when not using capture.
- Record Android version, ChatGPT app version, exact result, and relevant logs for each physical-device test.
