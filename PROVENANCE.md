# Provenance: restored Android captures

These are restored pre-merge captures. They are not newly generated or newly verified screenshots.

| Item | Value |
| --- | --- |
| Restored on | 2 December 2026, by an append-only commit (no force-push; the previous set stays in history) |
| Restoration source | `screenshots-android-review` at `a6a8f26` ("Android screenshots for feccdc2 (native-sync)") |
| Application commit captured | `feccdc2` on `native-sync` |
| Original CI run | Screenshots run 46674837984, Android job, 1 December 2026: instrumented tests "OK (16 tests)" |
| Original capture date | 1 December 2026 (published 15:20 UTC) |
| Replaces | `77ab8f4`: post-merge captures from run 46888589486, attempt 2, where 29 of 44 images were black (emulator display failure); not valid evidence |
| Relation to main | main `830313c` differs from `feccdc2` only in `README.md`; the application code is identical |

## What this set is, and is not

- It is the last known good capture set of the Android app code now on main, taken before the merge.
- It is not post-merge verification evidence. The post-merge Android instrumented tests on main passed 15 of 16 in each of two attempts, both failures attributed to the emulator environment; a full post-merge pass has not yet been recorded.
- Known open observation: in `ui/android-14-today-light-app-dark-system.png` (light app, dark system), the clock, signal and battery icons are dark but the Wi-Fi and notification icons are white. The cause is unresolved (it may be the emulator's system UI, which is not established) and needs a physical-device check. The automated status bar contrast check measures the clearest icon only, so it passed this capture.
