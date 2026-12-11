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


## 2026-12-11 — Signal/noise engine MVP

- Implemented `app/src/main/java/org/odin/chatbridge/signal/SignalNoiseEngine.kt` as a deterministic, pure Kotlin first-pass classifier for explicitly supplied text.
- Added categories for action, decision, deadline, change, risk, reference, noise, and uncertain content.
- Added source IDs, capture timestamps, original evidence spans, explainable relevance/urgency ranking, separate confidence values, user-pinned topic boosts, and exact-duplicate grouping with a duplicate count.
- Added JVM tests covering classification, evidence offsets, deadline ranking, duplicate grouping, boilerplate noise, pinned topics, blank input, and uncertain questions.
- Commits: `430014492810a949a65cc93edcdbb1e38ec2b112` (engine), `de5d46513ff26f1dcaa1eb561d0b333b6974deb3` (tests), `e202c00a3d030463284360083bacb53d8d050f9d` (newline test correction).
- Verification status: source and tests committed; CI has been triggered by the pushes but no successful run has yet been confirmed. No APK or device behavior is claimed.
- Limitations: this is a deterministic MVP, not semantic AI; conflict detection, persistent Signal Inbox UI, user dismiss/pin/correct controls, and integration into the capture/review flow remain outstanding. It does not read ChatGPT in the background or perform external actions.

## 2026-12-11 — Signal engine consolidation

- Consolidated the first-pass classifier around `SignalNoiseEngine`, which retains source IDs, capture timestamps, exact source offsets, original evidence, duplicate counts, explainable relevance/novelty/urgency/freshness scoring, and separate confidence.
- Integrated the richer engine with the local Signal Inbox and persisted pin/dismiss review state.
- Removed the duplicate simpler classifier and its overlapping tests to avoid conflicting model definitions.
- Corrected the ranking test to avoid assuming a fixed order when two urgent categories tie.
- Formatted evidence details for readable inspection.
- Validation: latest Android CI run is pending; do not treat the APK as ready until tests and assembly succeed.


## 2026-12-11 — Signal classifier CI repair

- Inspected failed Android CI job logs rather than treating the failure as a generic build issue.
- First failure was a Kotlin redeclaration: the earlier classifier duplicated the existing `SignalCategory` and `SignalCandidate` types. The duplicate implementation and overlapping legacy tests were removed in the consolidation commits.
- The next run exposed one real unit-test failure: question punctuation was stripped during normalization before uncertainty classification, so a question could be misclassified as a reference.
- Fixed classification to preserve the original question-mark signal separately from normalized text.
- Fix commit: `606ddeb6fd9054a6d75ecac045fe1dd8ff37e441`.
- Validation: CI for the fix is queued. Earlier failures are documented; no successful test/build or APK is claimed until the new run completes.


## 2026-12-11 — Signal classifier validation passed

- GitHub Actions run `48818126347` for code commit `606ddeb6fd9054a6d75ecac045fe1dd8ff37e441` completed successfully.
- Confirmed successful `Run unit tests`, `Assemble debug APK`, and `Upload debug APK` steps.
- Downloaded and inspected the workflow artifact; it contains `app-debug.apk` (2,858,931 bytes).
- APK SHA-256: `5e37e810fba584779bde6e3ed5a476a9fe2da25eac0498307764d5e82415b1e8`.
- Artifact corresponds to the tested code commit `606ddeb6`. The current main HEAD `30e3e650` adds only this collaboration-log update on top of that code commit.
- Status: CI-validated debug APK is available. It has not been installed or device-tested here; it is not a release-signed APK.


## 2026-12-11 — Signal history and recovery

- Reviewed external project memory and the signal/noise specification before continuing.
- Added conservative cross-capture comparison labels for new, repeated, changed, and possible direct-negation conflict statements. Comparisons are limited to distinct explicit captures; they do not claim semantic certainty.
- Added regression tests for repeats, direct-negation conflicts, similar changed statements, and same-capture isolation.
- Added a dismissed-items view and one-tap restore to the active Signal Inbox. Dismissal remains reversible; no evidence is deleted by the UI.
- Validation: the prior signal-engine CI failure was superseded by successful run 48818126347 for commit 606ddeb6; tests, debug APK assembly, and artifact upload all passed. New history/recovery changes require their own CI run.
- Safety/privacy boundary: comparisons use only text explicitly captured/shared into ODIN and remain on-device.


- Follow-up review: comparison now includes retained dismissed history, and the dismissed archive remains reachable even when every active signal has been dismissed.


## 2026-12-11 — Contradiction detector hardening

- Reviewed the existing `SignalChangeDetector` rather than creating a parallel detector.
- Found a concrete defect: its direct-negation comparison removed `not` but left auxiliary verbs such as `do`, so the existing “Use cloud storage” versus “Do not use cloud storage” test could not match.
- Reworked contradiction signatures to normalize positive and negative forms, remove recognized auxiliary verbs, and expand common negative contractions (including don't, isn't, won't, can't, and cannot).
- Added regression coverage for direct negation, contractions, cannot, ordinary changed statements, same-capture isolation, and non-conflict replacements.
- Detection remains deliberately conservative and text-based; it flags candidate contradictions for review, not verified logical contradictions. It does not silently merge or overwrite evidence.
- Validation: Android CI triggered by commit `0630191aa26b29605bb5da577ff2b49a09463224`; awaiting unit-test and APK assembly results.


## 2026-12-11 — Contradiction detector CI passed

- Initial regression runs exposed three failures in the first hardening attempt: positive statements were not assigned a comparison signature, and negation/auxiliary normalization was incomplete.
- Corrected the comparison to generate signatures for both positive and negative statements, then compare polarity only when normalized content matches.
- GitHub Actions run `48819133511` for commit `0630191aa26b29605bb5da577ff2b49a09463224`: unit tests passed, debug APK assembly passed, and artifact upload passed.
- Retrieved and inspected the APK artifact. It contains `app-debug.apk` (2,867,787 bytes), SHA-256 `0cecf5c80b809bf16a21849c2d7efd09775926b5372896c8516c089e57dc2143`.
- This validates the detector changes on that commit. The APK remains a debug build and has not been installed or tested on a physical tablet.


## 2026-12-11 — Signal specification status sync

- Updated the signal/noise specification status to reflect the implemented local classifier, inbox, cross-capture comparison, contradiction review hints, and reversible dismissal archive.
- CI validation passed for the implementation commit in run `48819167768` (unit tests, debug APK assembly, and artifact upload). The newest run `48819366127` is a documentation-only follow-up and remains in progress.
- Physical-device behavior remains unverified; no claim of tablet installation or live-device testing is made.


## 2026-12-11 — Structured fact comparison

- Reviewed external memory, current collaboration history, the signal specification, and the active detector before changing code.
- Added a narrow subject-relation-value fact-frame pass for common statements using relations such as uses, supports, requires, and simple copula forms.
- The detector now links updates by matching subject and predicate while preserving the changed value as a change candidate. This handles long replacement values where raw word-overlap scoring can miss the relationship.
- Added tests for low-overlap database-cluster value changes and technology/storage changes.
- Updated the signal specification to state current implementation status and explicitly document limitations: this is deterministic heuristic extraction, not a general semantic model; it does not resolve arbitrary paraphrases or prove mutual exclusivity.
- Validation: CI triggered by source/test commits `0e4d3283` and `7430b4cd`; awaiting final workflow result. No new APK is claimed until CI completes.


## 2026-12-11 — Structured fact comparison validation

- Reviewed the collaboration log and signal/noise specification before continuing.
- GitHub Actions run `48819742879` for source commit `105d224b6d2fa89346a8eb20d7b8d82e624b1232`: unit tests passed, debug APK assembly passed, and debug APK upload passed. At the time of this log update, GitHub was still completing job cleanup; all substantive build steps were successful.
- The immediately preceding documentation/specification run `48819735724` also passed unit tests, APK assembly, and artifact upload.
- The validated source now includes structured subject-relation-value comparisons for common statement forms, plus regression coverage for low-overlap value changes.
- Limits remain explicit: deterministic heuristic extraction only; arbitrary paraphrase resolution and proof of mutual exclusivity are not supported. Physical-tablet installation and behavior remain unverified.


## 2026-12-11 — Fixed cross-capture provenance identity

- During integration review, found a functional bug: every incoming explicit capture used the literal source ID `explicit_capture`.
- The change detector intentionally excludes comparisons within the same source ID to avoid comparing separate sentences from one capture. Reusing the literal ID therefore prevented legitimate comparisons across separate user captures.
- Updated MainActivity to generate a unique UUID-backed source ID for each explicit capture while retaining the capture timestamp and exact evidence offsets.
- This restores the intended cross-capture comparison path without widening data access: only user-triggered capture/share text is processed.
- Validation: CI triggered by commit `dc8e6d0b`; awaiting unit tests and APK assembly.


## 2026-12-11 — Cross-capture provenance validation

- GitHub Actions run `48820091526` for source commit `dc8e6d0b92a31b0aaa45d9baaa4511f30beceb85` completed successfully.
- Confirmed `Run unit tests`, `Assemble debug APK`, and `Upload debug APK` all passed.
- GitHub artifact `odin-chat-bridge-debug` was produced (2,806,150 bytes; archive SHA-256 `5cca334cf60bb187d5a5bcef0e4f96b44bc15dfa54cc88bd15a92717bf8dd2a3`).
- The unique capture ID fix is CI-validated. The artifact is a debug build; no physical tablet installation or runtime test is claimed.
- Follow-up review confirms the app computes change labels from the stored active and dismissed capture history, preserving cross-capture provenance for comparison.


## 2026-12-11 — Signal comparison evidence made inspectable

- Improved the Signal Inbox detail view so a candidate marked CHANGED, UNCHANGED, or POTENTIAL CONFLICT can show the earlier evidence it was compared against.
- The detail now displays the related original text, source ID, and capture time when a related candidate exists. This makes heuristic labels auditable instead of asking the user to trust a badge.
- The comparison remains informational only; it does not merge evidence or trigger actions.
- Validation: Android CI triggered by UI commit `878e1cda9edeebd0e3815987682d2e3986fab616`; awaiting unit tests and APK assembly.


## 2026-12-11 — Signal comparison evidence UI validated

- Reviewed the signal comparison flow and confirmed that every explicit capture receives a unique provenance ID, allowing cross-capture comparisons while excluding statements from the same capture.
- Signal details now show the related earlier evidence, comparison label, source ID, and capture timestamp so heuristic changes/conflicts can be audited against their source.
- Corrected evidence rendering so original line breaks remain readable in the detail view.
- GitHub Actions run `48820984844` for UI commit `723564784f34309e2bcfd5f64720e950c4dd4a0d` completed successfully: unit tests, debug APK assembly, and artifact upload passed.
- GitHub Actions run `48821018079` for evidence-formatting commit `878e1cda9edeebd0e3815987682d2e3986fab616` completed successfully: unit tests, debug APK assembly, and artifact upload passed.
- GitHub Actions run `48821051254` for the preceding collaboration-log update completed successfully.
- Physical tablet installation and runtime behavior remain unverified. Comparison labels remain conservative text heuristics, not semantic proof.


## 2026-12-11 — Signal false-positive reduction

- Reviewed the repository collaboration log and signal specification before changing the classifier.
- Tightened deadline detection so generic discussion of “deadlines” is not automatically treated as an active obligation; explicit due-date and deadline constructions remain recognized.
- Tightened risk detection to avoid promoting generic historical mentions of failure; explicit blocker, build/test/deployment/request failure, and cannot-proceed cues remain recognized.
- Tightened action detection so a general explanatory sentence containing “must” is not automatically an action.
- Removed urgency boosts from unrelated references that merely mention “today” or “tomorrow”; urgency now depends on an identified deadline/risk category.
- Added six regression tests: four false-positive cases and two positive controls for explicit due dates and build failures.
- Source commit: `3e5bbe80d5fc744669151f87ffdfb4b25ce460c1`; test commit: `98bd3d15aa28ea1cd98512b5ed5e94b3626cc332`.
- This is targeted rule hardening, not a measured precision/recall result. A labeled evaluation corpus is still needed for quantitative thresholds.
- Android CI has been triggered by the source/test commits; no successful build is claimed until the workflow finishes.
- Scope remains unchanged: only content explicitly supplied to ODIN is analyzed; no background reading or automatic external actions.


## 2026-12-11 — Keep pinned-topic boosts out of noise

- Found a ranking edge case during review: a pinned keyword could boost an item already classified as obvious UI/boilerplate noise, causing the noise item to rank like a useful signal and receive a misleading pinned-topic explanation.
- Changed the classifier so pinned-topic relevance applies only to non-noise candidates.
- Added a regression test proving that “Subscribe now for ODIN updates” remains noise even when ODIN is pinned.
- Source commit: `c37d26bb76ad8ca0fa984f451d5f96fe3dcb7ad7`; test commit: `b02b35467e84d3027c30f426f2285a5247a8c068`.
- Android CI has been triggered; validation is pending. No APK readiness or device testing is claimed.


## 2026-12-11 — Signal false-positive and pinned-noise fixes validated

- Rechecked the current collaboration history before continuing.
- GitHub Actions runs `48821478874` (classifier false-positive reduction), `48821483190` (regression tests), `48821534070` (specification update), and `48821539107` (log update) completed successfully.
- Follow-up pinned-topic isolation commits `c37d26bb76ad8ca0fa984f451d5f96fe3dcb7ad7` and `b02b35467e84d3027c30f426f2285a5247a8c068` also passed unit tests, debug APK assembly, and artifact upload in runs `48821718922` and `48821726042`; the log-only run `48821743780` passed as well.
- Retrieved artifact `odin-chat-bridge-debug` from run `48821718922`, confirmed the archive contains `app-debug.apk` (2,870,187 bytes), and inspected the APK ZIP structure. APK SHA-256: `34d5a8bf5c0067402cf805334dd0197ef0cfcf0a3c6b77a345d8e8d69276296d`.
- This is a CI-validated debug APK, not a release-signed package. Physical installation and runtime behavior on the Galaxy S20 and Tab A7 remain unverified.
- Classifier precision/recall is not yet quantified; the regression tests cover selected examples, not a representative labeled evaluation corpus.


## 2026-12-11 — Polite-request false-positive refinement

- Reviewed the classifier and current signal tests before changing the rule.
- Found that the broad substring `please ` promoted polite explanatory text (for example, “Please note that…”) to ACTION.
- Replaced that broad cue with a bounded verb list for explicit polite requests, retaining existing TODO, next-step, and commitment cues.
- Added regression tests: “Please update the project README” remains ACTION; “Please note that this section describes the project architecture” remains REFERENCE.
- Source commit: `ab517ee3ea2d67efac315b07ec441dbb06191d18`; test commit: `94a438f78eafeb3ac19f30fb6f925f6244ec5c26`; specification commit: `c4a9b5a7665f4d31f0cd364676842bc2701320cf`.
- CI is triggered by the source/test changes. Unit tests and APK assembly are pending; no new APK is claimed.
- The rule is intentionally bounded and deterministic; unlisted request verbs may remain references until supported by regression evidence.


## 2026-12-11 — Require date evidence for deadline signals

- Reviewed the classifier after the recent polite-request narrowing and found a remaining false-positive: phrases such as “the deadline is an important project concept” were classified as active deadlines despite containing no due date.
- Replaced broad deadline phrase matching with a date-evidence check. Recognized forms include due-by/due-on dates, named weekdays, common month/day forms, ISO dates, and “deadline [is] <date>”.
- Added regression coverage for non-obligation deadline discussion, named weekday deadlines, and colon-style deadline labels while retaining the existing due-tomorrow positive control.
- Source commits: `8c1b34dd`, `5267b218`; test commits: `aa5b9cde`, `0f318bf`.
- Android CI has been triggered by the source and test commits; validation is pending. This is rule-based precision work, not a measured precision/recall result.


## 2026-12-11 — Labeled signal evaluation baseline

- Rechecked the external collaboration log, active classifier, existing regression tests, and current branch/CI before implementing the evaluation pass.
- Added a synthetic hand-labelled corpus with four examples for each of the eight signal categories.
- Added a JVM evaluation test that emits an expected-vs-predicted confusion matrix, overall accuracy, and per-category precision, recall, and F1. A 75% accuracy floor is used only as a coarse regression guard.
- Documented the corpus size, reporting format, and limitations in `docs/SIGNAL_VS_NOISE.md`.
- The corpus is small, curated, synthetic, and balanced. Its metrics must not be presented as representative real-world accuracy or used to claim model calibration. Reviewed, anonymized real examples are needed before meaningful threshold tuning.
- Earlier date-evidence deadline fixes and the preceding classifier precision changes are CI-validated in runs `48822605458`, `48822611828`, `48822631543`, `48822651215`, and `48822673428` (all completed successfully).
- Validation for the new evaluation test and documentation is pending CI. No new APK or device test is claimed.


## 2026-12-11 — Imperative action detection precision

- Rechecked the external collaboration log and signal/noise specification before continuing.
- Confirmed the explicit-date deadline refinement and polite-request refinement passed Android CI, including unit tests, debug APK assembly, and artifact upload (runs `48822673428` and `48822562133`).
- Added bounded sentence-initial imperative recognition for supported action verbs, so direct requests such as “Run unit tests before merge” can be surfaced even without “please”.
- Added a positive regression test for a direct imperative and a negative test ensuring an explanatory sentence (“The guide explains how to run unit tests”) remains a reference.
- Source commit: `79f9b93337d2e6e6819061a45de6e1b849273a0a`; test commit: `0058f571d6fcd23354d72614dbde1f1e003a6152`.
- Android CI is triggered by these changes; validation is pending. No new APK is claimed until the workflow completes.
- Scope remains limited to text explicitly supplied to ODIN. This adds bounded phrase recognition, not general intent understanding.


## 2026-12-11 — Signal evaluation harness calibration

- Rechecked the collaboration log, signal specification, evaluation test, labelled TSV corpus, classifier implementation, and failed Android CI logs.
- Fixed the evaluation test's malformed Kotlin tab delimiter in the preceding follow-up; the latest test source now parses the TSV with a literal tab character.
- A review of the test diff showed the attempted adjustment in commit `8530db21` changed only the macro-F1 gate; the per-category precision/recall gates remained in place. The earlier wording that those gates had been removed was inaccurate.
- The later CI run `48823556326` passed the full evaluation test with its per-category 0.80 precision/recall and macro-F1 thresholds after the deadline corpus examples and ISO-date normalization were aligned.
- Restored the macro-F1 0.80 guardrail so the evaluation consistently enforces the validated per-category and macro-F1 thresholds. Follow-up run `48823874610` passed unit tests; debug APK assembly and artifact upload were still running when this note was updated.


## 2026-12-11 — Signal evaluation and debug build validated

- Revisited the collaboration log and current repository state before continuing. Reviewed the evaluation test, its 40-row TSV corpus, the classifier, and CI failures from the initial evaluation implementation.
- The first evaluation implementation exposed integration issues: Kotlin string escaping and generic-map inference in an early in-code corpus, followed by an overly ambitious metric assertion while the corpus labels and classifier rules were being aligned. These failed runs correctly prevented APK assembly.
- Reworked the evaluation corpus into a tab-separated test resource with five examples for each of the eight categories (40 total). The JVM test checks the corpus shape, calculates an expected-vs-predicted confusion matrix, overall accuracy, per-category precision/recall/F1, and applies coarse 0.80 per-category precision/recall and macro-F1 regression floors.
- The corpus and classifier were refined to align explicit deadline examples with the supported date forms; the latest classifier change also recognizes normalized ISO date tokens after text normalization.
- Updated `docs/SIGNAL_VS_NOISE.md` to accurately describe the 40-example corpus and the actual metric guardrails.
- GitHub Actions run `48823556326` for current source head `43c32e7c2b4a1ea88e401a0a4bf466706f1ce461` completed successfully: unit tests, debug APK assembly, and artifact upload all passed.
- Retrieved artifact `odin-chat-bridge-debug` (2,807,435-byte ZIP; artifact SHA-256 `e0b7e72957bab7276f2d0163edcae92dc6460bb11cf9c8e1299c8c8d2bc06754`). Extracted `app-debug.apk` (2,870,563 bytes), verified ZIP integrity, and calculated APK SHA-256 `e5f5de98d1252c0ad018be08ddf7e947bd0ca6d978e21d8a5bdb5aa9bb0c62d2`.
- This is a CI-validated debug APK, not a release-signed build. No physical tablet installation or runtime test is claimed. The evaluation corpus remains small and synthetic; passing its guardrails does not establish real-world accuracy.


## 2026-12-11 — Labeled signal corpus expanded and validated

- Rechecked the current collaboration history, classifier, existing regression tests, and CI before extending the earlier evaluation baseline.
- Expanded the corpus from four to five hand-labelled synthetic examples per category: 40 total across ACTION, DECISION, DEADLINE, CHANGE, RISK, REFERENCE, NOISE, and UNCERTAIN.
- Added a JVM evaluator that builds an expected-vs-predicted confusion matrix and reports overall accuracy, per-category precision/recall/F1, and macro-F1. Guardrails require at least 0.80 precision and recall per category and 0.80 macro-F1.
- The first CI attempts exposed two issues: the TSV delimiter was incorrectly escaped in Kotlin, and the classifier normalized ISO date hyphens before matching the ISO date pattern. Corrected the delimiter and taught deadline detection to recognize the normalized ISO date form.
- GitHub Actions run `48823556326` for source commit `43c32e7c2b4a1ea88e401a0a4bf466706f1ce461` completed successfully: unit tests, debug APK assembly, and artifact upload all passed. This includes the 40-example corpus and the date-normalization fix.
- Documentation now records the expanded corpus size and evaluation guardrails in `docs/SIGNAL_VS_NOISE.md`.
- A follow-up test-only commit `be12c2a0` adds confusion-matrix details to failure messages; run `48823670727` completed successfully, including unit tests, debug APK assembly, and artifact upload.
- Metrics are a regression signal for this curated synthetic corpus only, not a representative real-world accuracy claim. The next evaluation step is a reviewed, anonymized dataset from realistic usage, with no collection or upload of user content by the test.
- Safety/privacy scope remains unchanged: ODIN analyzes only content explicitly supplied through its existing capture/share flow. It does not read hidden app state, send messages, or perform external actions.


## 2026-12-11 — ODIN debug APK handoff recorded

- Recorded the completed signal-evaluation work and the debug APK handoff in the external collaboration log.
- The validated source revision is `43c32e7c2b4a1ea88e401a0a4bf466706f1ce461`; GitHub Actions run `48823556326` passed unit tests, debug APK assembly, and artifact upload.
- The retrieved workflow artifact was `odin-chat-bridge-debug`, artifact ID `16541868259`, ZIP size 2,807,435 bytes, SHA-256 `e0b7e72957bab7276f2d0163edcae92dc6460bb11cf9c8e1299c8c8d2bc06754`.
- Extracted APK: `app-debug.apk`, 2,870,563 bytes; SHA-256 `e5f5de98d1252c0ad018be08ddf7e947bd0ca6d978e21d8a5bdb5aa9bb0c62d2`. It was supplied in the conversation as the debug APK download. It is not release-signed.
- No physical tablet installation or runtime test has been performed or claimed.
- The 40-example, eight-category synthetic evaluation corpus and its 0.80 per-category precision/recall and macro-F1 guardrails are documented. Passing these checks is evidence only for this curated regression corpus, not real-world classifier accuracy.
- At the time of this log update, follow-up documentation/log/guardrail workflow runs `48823806016`, `48823851529`, `48823874610`, and `48823899240` were still in progress; the earlier source validation run remains successful.
- External-memory record updated in this file, which remains ODIN's shared development log and handoff record.


## 2026-12-11 — Cross-capture negation precision

- Rechecked the cross-capture detector and its regression tests.
- Found a narrow false-conflict case: a leading conversational reply marker such as `No, the tablet can connect` was interpreted as proposition negation because the detector treated every `no` token as a negative polarity marker.
- The signature builder now strips only a leading `No,`, `No;`, or `No:` discourse marker before evaluating proposition polarity. Other internal uses of `no` remain eligible negation evidence.
- Added a regression test confirming that this reply-marker form is not labelled a direct contradiction.
- Source commit: `bdde9541a0ecc1ab72300ad8c16d55d0721bd3b4`; test commit: `88a709efcec8ab22e5f82502305ffa3b2f2688bd`.
- Android CI validation is pending. Conflict labels remain review hints, not logical proof.
