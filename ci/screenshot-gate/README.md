# Screenshot Quality Gate

Added on the `uat-refinement` branch, 2 December 2026, after run 46888589486 published 29 black Android captures
over the approved set (the workflow published with `if: always()` and a force-push before checking the UI tests).

## Flow

1. The Screenshots workflow builds each app, runs its UI tests and takes the captures into `shots/<platform>`.
2. `gate.py` runs whatever happened before it, and writes `gate-<platform>.json` and `.md` (also shown in the run summary).
   It passes only when:
   - the UI test step succeeded, and its log shows a passing summary with exactly the expected number of tests
     (Android 17, iOS 15) and no failures;
   - every capture in `manifest.json` is present, decodes fully, and has the expected size;
   - no capture is black (97% or more of pixels near black) or blank (uniform, standard deviation below 3);
   - no system dialog was logged (`ui/system-dialogs.txt`), and there is no unexpected file, such as an
     `-after-3s` failure diagnostic.
3. The captures, the gate report and the gate's own test log are uploaded as artifacts on every outcome, for diagnosis.
4. Only if every step passed does `publish.sh` append one commit, with `PROVENANCE.md` (app commit, platform, run id and
   attempt, test count, SHA-256 of every file), to:
   - `screenshots-<platform>-candidate` for runs on `main`
   - `screenshots-<platform>-review` for any other branch

   It never force-pushes. A push that isn't a fast-forward (another run published first) is rejected, not retried.
   It refuses to write to the approved branches.
5. The approved branches, `screenshots-ios` and `screenshots-android`, change only when a person runs **Promote
   screenshots** (manual, from `main`) with the run id, the full app commit SHA and the approval box ticked, after
   reviewing every capture of that run. `promote.sh` checks the run is a completed Screenshots run on `main` for that
   commit, that the platform's job succeeded and that the candidate branch holds a gated commit for exactly that run and
   commit, then appends a commit with the candidate's files. Nothing promotes automatically.

The gate's own tests (`test_gate.py`, valid and invalid inputs, plus publishing and promotion against a local repository)
run in the workflow before the gate. If they fail, nothing is published. Run them locally with
`python3 ci/screenshot-gate/test_gate.py` (needs Pillow).

**Portability (3 December 2026).** The first CI run of the gate (46916311023) failed on both platforms before checking
any capture: Pillow 11.0.0 had no wheel for the Ubuntu runner's Python 3.14, and `publish.sh` used a Bash array, which
is "unbound" when empty under `set -u` on the macOS runner's Bash 3.2. The workflow now pins Python 3.12 for the gate
and installs Pillow from wheels only; `publish.sh` uses no arrays, and a test rejects arrays and Bash 4 features in
the scripts.

## Changing what is required

Edit `manifest.json` in a reviewed commit when a UI test adds, renames or removes a capture, when the number of UI tests
changes, or when the CI simulator or emulator model changes size. The gate fails until the manifest matches. Use that
failure as the prompt to look at the new captures. Don't loosen the manifest to make a run pass.

## What the gate cannot detect

The gate stops broken runs from being published. A pass does not mean the captures are correct. A person must still
review them before promotion. It cannot detect:

- A plausible capture of the wrong state: the wrong screen, a missing or extra element, a layout or spacing regression,
  clipped or truncated text, wrong colours, or a mismatch with the design.
- Partial problems: a black or blank region covering less than 97% of the image, a toast, keyboard, scrim or overlay
  in the wrong place, or a dialog belonging to this app (only "isn't responding" dialogs from other apps are logged).
- Status bar faults beyond what the Android tests already assert (icon contrast of 3:1). This includes the open
  observation of mixed status bar icons in capture 14.
- A stale capture identical to an earlier run's. The SHA-256 list makes this checkable by hand, but the gate does not
  compare runs.
- Anything about real devices or real assistive technology. Simulator and emulator captures are not proof of VoiceOver
  or TalkBack behaviour, or of how the apps look on physical hardware.
- Whether the test log is truthful. It trusts the test runner's own summary.
- Manual pushes by someone with write access. Branch protection is not configured for the screenshot branches: this
  repository's token cannot change it, and doing so needs the owner.
