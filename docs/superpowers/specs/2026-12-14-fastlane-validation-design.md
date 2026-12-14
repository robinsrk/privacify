# Fastlane metadata validation in CI — design

## Intent

The fastlane tree is what IzzyOnDroid and F-Droid show for Privacify, and its
limits are enforced by the store, not by us. Issue #8 was exactly that: a
897-character changelog that fastlane silently truncates, found by a reviewer
after the release. Izzy's fastlane documentation points at a GitHub action
([`ashutoshgngwr/validate-fastlane-supply-metadata`][action]) that checks the
whole tree statically, so the failure can move from review to CI.

[action]: https://github.com/ashutoshgngwr/validate-fastlane-supply-metadata

## Goals

- Every pull request and every push to `main` reports whether the fastlane tree
  is valid, before a release tag exists.
- The check fails when the changelog for the current `versionCode` is missing
  or empty, which the third-party action does not look at.
- The workflow is cheap (~15 s), needs no secrets, and can be made a required
  status check without ever sitting "Expected" on an unrelated PR.

## Non-goals

- No Gradle build, unit tests or lint in this workflow.
- No upload, deploy or store publishing.
- No validation of the pro module or of APKs.

## Anti-goals

- A check that only runs on tags: it would repeat the #8 feedback loop.
- A path filter that leaves a required check pending on PRs that do not touch
  `fastlane/`.
- Duplicating the action's rules in our own script — the action owns them, and
  a copy would drift.

## Constraints

- The action is a Docker action, so the job runs on `ubuntu-latest`.
- It reads `./fastlane/metadata/android` and validates: `title.txt` ≤ 30,
  `short_description.txt` ≤ 80, `full_description.txt` ≤ 4000, each
  `changelogs/*.txt` ≤ 500, `icon.png` exactly 512×512 PNG,
  `featureGraphic.png` exactly 1024×500 and opaque, `promoGraphic` 180×120,
  `tvBanner` 1280×720, screenshots 320–3840 px per edge with an edge ratio
  ≤ 2.3.
- It also reads every file in `images/` as an image, so a stray `.DS_Store`
  (untracked, macOS-only) fails a local run. CI checkouts are clean.
- The app version lives in `app/build.gradle.kts` as `versionCode = <n>`.

## Approaches

1. **Standalone workflow on all PRs and pushes to `main`** — always reports, so
   it is safe to require; runs in ~15 s; `workflow_dispatch` for manual runs.
2. **Path-filtered workflow (`fastlane/**`)** — fewer runs, but a required check
   with a path filter blocks PRs that do not touch metadata.
3. **A step inside `release.yml` / `pre-release.yml`** — validation only happens
   when the tag is already pushed, which is too late for the #8 class of bug.

Chosen: **1**, plus one step of our own for the versionCode↔changelog rule.

## Design

New file `.github/workflows/fastlane.yml`:

- Triggers: `pull_request`, `push` to `main`, `workflow_dispatch`.
- `permissions: contents: read`; concurrency group per workflow+ref with
  `cancel-in-progress`.
- One job `validate` on `ubuntu-latest`:
  1. `actions/checkout@v4`.
  2. `ashutoshgngwr/validate-fastlane-supply-metadata@v2.1.0` with
     `fastlaneDir: ./fastlane/metadata/android` (exact tag, so an upstream
     rewrite cannot silently change the rules).
  3. A bash step that parses `versionCode` from `app/build.gradle.kts`, requires
     `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` to exist and
     be non-empty, and prints its length. Uses `::error file=...::` annotations
     so the failure points at the missing file.

Decisions left as ours unless corrected:

- `usePlayStoreLocales` stays `false` (its default): our locale is `en-US`,
  which Play accepts, but F-Droid-style codes such as `de` are legitimate in
  this tree and must not be rejected.
- The workflow lands on `main` and is cherry-picked to `design/m3-expressive`,
  the same pattern as the changelog fix, so both lines run it.
- The new check is not wired as `needs:` into the release workflows; branch
  protection on `main` is the gate, and a tag is cut from `main`.

## What is left to the builder

Nothing structural. The two step bodies and the YAML are specified in the plan.
