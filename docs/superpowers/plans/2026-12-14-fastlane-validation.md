# Fastlane Validation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Validate the fastlane metadata tree on every PR and every push to `main`, and fail when the changelog for the current `versionCode` is missing.

**Architecture:** One standalone GitHub Actions workflow that runs the third-party Docker validator linked by IzzyOnDroid's docs, followed by a small bash step enforcing the versionCode↔changelog rule the validator does not cover.

**Tech Stack:** GitHub Actions (YAML), `ashutoshgngwr/validate-fastlane-supply-metadata@v2.1.0`, bash + `sed`/`wc`.

**Spec:** `docs/superpowers/specs/2026-12-14-fastlane-validation-design.md`

## Global Constraints

- Runs on `ubuntu-latest` only (Docker action).
- No secrets, `permissions: contents: read`.
- Fastlane path: `./fastlane/metadata/android`.
- Version source: `versionCode = <n>` in `app/build.gradle.kts` (currently `28`).
- Exact action tag `v2.1.0`, not the floating `v2`.
- `usePlayStoreLocales` stays at the action default (`false`).

## Review Focus

- A PR that touches no fastlane file must still report a result (no path filter, so a required check cannot hang).
- A bumped `versionCode` with no changelog file must fail, naming the exact missing path.
- An empty changelog file (`0 bytes`) must fail even though the file exists.
- Characters, not bytes: a changelog of 490 `•` bullets would be 1470 bytes; the action counts UTF-8 runes, and our own step must not compare byte counts to 500.
- A stray `.DS_Store` in `fastlane/.../images/` must not be committed (CI checkouts are clean; local runs are not).

---

### Task 1: Add the `Fastlane metadata` workflow

**Files:**
- Create: `.github/workflows/fastlane.yml`

**Interfaces:**
- Consumes: `app/build.gradle.kts` (`versionCode`), `fastlane/metadata/android/en-US/**`.
- Produces: a workflow named `Fastlane metadata` with job `validate`, which later PRs and the cherry-pick to `design/m3-expressive` rely on.

- [ ] **Step 1: Write the workflow**

```yaml
name: Fastlane metadata

# Validates the fastlane tree against the store limits (title 30, short
# description 80, full description 4000, each changelog 500, icon 512x512,
# feature graphic 1024x500 and opaque, screenshot sizes and edge ratio) and
# fails when the changelog for the current versionCode is missing. Runs on
# every pull request and on main, so a broken tree is caught before a
# release tag is cut, not after.

on:
  pull_request:
  push:
    branches: [main]
  workflow_dispatch:

permissions:
  contents: read

concurrency:
  group: fastlane-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true

jobs:
  validate:
    name: Validate fastlane tree
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Validate metadata against the store limits
        uses: ashutoshgngwr/validate-fastlane-supply-metadata@v2.1.0
        with:
          fastlaneDir: ./fastlane/metadata/android

      - name: Require a changelog for the current versionCode
        run: |
          set -euo pipefail
          version_code="$(sed -n 's/^.*versionCode *= *\([0-9][0-9]*\).*$/\1/p' app/build.gradle.kts | head -n 1)"
          if [ -z "$version_code" ]; then
            echo "::error file=app/build.gradle.kts::Could not read versionCode"
            exit 1
          fi
          changelog="fastlane/metadata/android/en-US/changelogs/${version_code}.txt"
          if [ ! -s "$changelog" ]; then
            echo "::error file=${changelog}::Missing or empty changelog for versionCode ${version_code}"
            exit 1
          fi
          characters="$(wc -m < "$changelog" | tr -d '[:space:]')"
          echo "versionCode ${version_code}: ${changelog} (${characters} characters)"
```

- [ ] **Step 2: Verify the YAML parses and the steps behave**

Run:
```bash
python3 -c "import yaml,sys; d=yaml.safe_load(open('.github/workflows/fastlane.yml')); print(d['name'], d[True].keys(), d['jobs']['validate']['steps'][2]['run'][:40])"
```

Expected: `Fastlane metadata dict_keys(['pull_request', 'push', 'workflow_dispatch']) …`

- [ ] **Step 3: Verify the versionCode guard against the real tree and against a missing-file case**

Run:
```bash
bash -c 'version_code="$(sed -n "s/^.*versionCode *= *\([0-9][0-9]*\).*$/\1/p" app/build.gradle.kts | head -n 1)"; changelog="fastlane/metadata/android/en-US/changelogs/${version_code}.txt"; [ -s "$changelog" ] && echo "pass: $changelog" || echo "fail: $changelog"'
```

Expected: `pass: fastlane/metadata/android/en-US/changelogs/28.txt`

Run: the same with `en-US/changelogs/999999.txt`

Expected: `fail: fastlane/metadata/android/en-US/changelogs/999999.txt`

- [ ] **Step 4: Verify the third-party validator passes on a clean tree**

Run (needs Go; mirrors what the Docker action runs):
```bash
TMPDIR_CLONE=$(mktemp -d) && git clone -q --depth 1 https://github.com/ashutoshgngwr/validate-fastlane-supply-metadata.git "$TMPDIR_CLONE/v"
CLEAN=$(mktemp -d) && git archive HEAD fastlane | tar -x -C "$CLEAN"
(cd "$TMPDIR_CLONE/v" && go run . -fastlane-path="$CLEAN/fastlane/metadata/android")
```

Expected: `found 0 errors!`

- [ ] **Step 5: Commit**

```bash
git add .github/workflows/fastlane.yml
git commit -m "ci(fastlane): validate store metadata on pull requests and main"
```

### Task 2: Record the design and plan

**Files:**
- Create: `docs/superpowers/specs/2026-12-14-fastlane-validation-design.md`
- Create: `docs/superpowers/plans/2026-12-14-fastlane-validation.md`

- [ ] **Step 1: Commit both documents with the workflow's rationale**

```bash
git add docs/superpowers/specs/2026-12-14-fastlane-validation-design.md docs/superpowers/plans/2026-12-14-fastlane-validation.md
git commit -m "docs: describe the fastlane validation workflow"
```

### Task 3: Run the check on `design/m3-expressive`

**Files:**
- Modify: `design/m3-expressive` (cherry-pick of the two commits)

- [ ] **Step 1: Cherry-pick onto the branch worktree**

```bash
git -C .worktrees/m3-expressive/free cherry-pick <workflow-commit> <docs-commit>
```

Expected: clean, no conflicts (the branch does not touch `.github/`).

- [ ] **Step 2: Confirm the branch tree passes the validator too**

Run the Task 1 Step 4 command with `--fastlane-path` pointed at
`.worktrees/m3-expressive/free/fastlane/metadata/android`.

Expected: `found 0 errors!`

- [ ] **Step 3: Push both branches**

```bash
git push origin main design/m3-expressive
```

Expected: both fast-forward on `origin`.
