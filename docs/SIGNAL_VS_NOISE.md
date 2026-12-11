# Signal vs. Noise: ODIN Intelligence Layer

Status: implemented MVP; Android CI validation passed for the current signal/history feature set. Physical-device validation remains outstanding.
Owner: ODIN
Principle: **Detect the signal. Preserve the evidence. Never confuse confidence with permission.**

## Goal

Help ODIN distinguish information that changes what the user should know or do from repetition, irrelevant chatter, stale context, boilerplate, and incidental UI text.

This is an intelligence layer over information ODIN is explicitly allowed to receive. It does not grant new access to private app data, hidden ChatGPT state, notifications, or background screens.

## Operating rules

1. **Scope first.** Process only content deliberately supplied to ODIN through its existing user-triggered capture/share flows or other separately authorized sources.
2. **Keep evidence.** Every extracted signal points to the exact source span and retains source, capture time, and context.
3. **Separate facts from inference.** Label extracted facts, inferred meaning, and suggested actions separately.
4. **Score, do not silently discard.** Rank candidate items by relevance, novelty, urgency, confidence, freshness, and user-defined importance. Low-ranked material remains recoverable.
5. **Deduplicate carefully.** Merge near-duplicates only when their meaning and source provenance are retained. Conflicting claims must remain visible as conflicts.
6. **Respect time.** Mark stale information and prefer newer evidence only when it is genuinely about the same fact.
7. **Explain the ranking.** Each surfaced item gets a short reason such as “new decision”, “deadline”, “repeated”, “outdated”, or “low confidence”.
8. **Ask before consequential action.** Detection, prioritization, and recommendations never authorize sending, deleting, purchasing, changing settings, or other external actions.
9. **Fail safely.** If source boundaries, intent, or confidence are unclear, show “uncertain” and let the user decide.
10. **Privacy by default.** Prefer on-device processing, bounded retention, and user-visible controls. Do not create a conversation-content archive by default.

## Candidate pipeline

```text
Authorized input
  -> source and timestamp tagging
  -> text cleanup (remove UI noise, preserve original)
  -> segmentation into claims, requests, decisions, deadlines, and events
  -> duplicate / near-duplicate detection
  -> relevance + novelty + urgency + freshness + confidence scoring
  -> conflict and uncertainty checks
  -> ranked Signal Inbox with evidence and explanation
  -> user review / dismiss / pin / correct
```

## Signal categories

- **Action:** an explicit request or next step.
- **Decision:** a choice made or constraint agreed.
- **Deadline:** a date, time, or time-sensitive obligation.
- **Change:** a meaningful difference from earlier known information.
- **Risk:** a credible warning, blocker, or failure.
- **Reference:** information likely to be useful later.
- **Noise:** repetition, irrelevant boilerplate, incidental UI text, or content outside the user's current goal.
- **Uncertain:** insufficient evidence to classify confidently.

## Ranking model

Use an explainable weighted score, initially configurable rather than treated as truth:

`score = relevance + novelty + urgency + freshness + user_priority - duplication_penalty`

Confidence is displayed separately and must not be hidden inside the score. A high-urgency, low-confidence item is flagged for verification, not promoted as fact. User pins and corrections outrank inferred preferences.

## User controls

- Pin / mark important
- Dismiss as noise
- Mark duplicate
- Correct category or summary
- Show original evidence
- Show why an item ranked highly
- Adjust topic priorities
- Clear the local Signal Inbox and its derived index

## MVP acceptance criteria

- A pure Kotlin classifier/ranker can be unit-tested without Android services.
- Every surfaced item includes a source reference and original evidence span.
- Repeated text is grouped without losing provenance.
- Contradictory statements are flagged, not merged into one claim.
- Low-confidence results are visibly marked uncertain.
- The user can inspect dismissed items and reverse a dismissal.
- Successive explicit captures are compared for repeats, likely changes, and possible direct-negation conflicts; these are review hints, not verified facts.
- No network upload is required for the MVP.
- The feature cannot trigger Accessibility insertion, tap Send, or perform external actions.
- Existing explicit capture and guarded insertion safety rules remain unchanged.

## Suggested implementation sequence

1. Add data models: `SignalCandidate`, `SignalEvidence`, `SignalScore`, and `SignalCategory`.
2. Implement deterministic text normalization, segmentation, exact deduplication, and explainable ranking as pure Kotlin.
3. Add unit tests for duplicates, stale items, conflicts, low confidence, and source preservation.
4. Add a local Signal Inbox UI with pin, dismiss, correction, and evidence inspection.
5. Integrate only with content already deliberately captured or shared into ODIN.
6. Evaluate on a small, user-reviewed test set before considering any automated model-based classifier.

## Non-goals

- Reading ChatGPT in the background or scraping hidden app state.
- Treating notifications or accessibility events as an unrestricted data feed.
- Automatically sending messages or executing inferred tasks.
- Silently deleting information because a model judged it unimportant.
- Presenting a relevance score as objective truth.

## Product motto

**Less noise. More signal. Evidence before inference. User before automation.**


## Implementation status (2026-12-11)

The current Android implementation includes a deterministic on-device classifier, ranked local inbox, provenance-bearing evidence, duplicate grouping, reversible dismissal, pinning, and conservative cross-capture comparison. The comparison layer now uses narrow subject-relation-value fact frames for common statements (for example, an app uses a particular storage type) before falling back to token overlap. This improves change linking when the changed value is long or shares few words with the previous value.

This remains a heuristic, not a language model or general semantic understanding. It does not resolve pronouns, infer unstated facts, understand arbitrary paraphrases, or prove that two different values are mutually exclusive. Such cases must remain reviewable and uncertain. Any future model-based layer requires a reviewed evaluation set, on-device/privacy review, and explicit acceptance thresholds before it can affect ranking.


## False-positive reduction pass (2026-12-11)

The first-pass classifier now avoids treating generic discussion of deadlines, historical failures, or every occurrence of “must” as actionable signals. Deadline classification requires a more explicit due-date/deadline construction; risk classification uses clearer blocker/failure phrases; action classification favors explicit requests and next-step language. Urgency is no longer boosted merely because an unrelated reference mentions “today” or “tomorrow”. Regression tests cover these negative cases alongside explicit deadline and build-failure positives. This is a targeted precision improvement, not a measured precision/recall claim; a labeled evaluation corpus is still needed before tuning thresholds quantitatively.


### Polite-request precision refinement (2026-12-11)

The action classifier no longer treats every sentence beginning with “please” as an action. It recognizes a bounded set of explicit request verbs (for example, update, review, send, check, fix, and verify), while polite explanatory phrasing such as “Please note that…” remains reference information. Positive and negative regression tests cover both cases. This remains a deterministic phrase rule and may classify unlisted request verbs as references.


## Labeled evaluation baseline (2026-12-11)

A synthetic, hand-labelled corpus now exercises all eight classifier categories with five examples per category (40 examples total). The examples live in `app/src/test/resources/signal-evaluation-corpus.tsv`. The JVM test reports an expected-vs-predicted confusion matrix, overall accuracy, and per-category precision, recall, and F1, plus macro-F1. Initial regression guardrails require at least 0.80 precision and recall for every category and at least 0.80 macro-F1.

Run it with the repository's normal unit-test task. The report is emitted in the test output with rows representing expected labels and columns representing predicted labels. CI also assembles the debug APK after unit tests pass.

Limitations: the corpus is deliberately small, curated, synthetic, and balanced. It is useful for detecting regressions against known examples, not estimating real-world accuracy, calibration, or generalization. These guardrails are not product-quality acceptance thresholds. Expand it with reviewed, anonymized examples before tuning classifier rules or treating the metrics as representative. No user content is uploaded or collected by this test.
