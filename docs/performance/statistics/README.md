# Statistics rendering benchmark

Measured on December 25, 2026 using an Android 16 / API 36 x86_64 emulator, a 60 Hz display, and a debug build. EGL renderer: `emulation`. These results do not represent physical-device or release-build performance.

## Implementation change

The statistics skeleton previously used ShimmerFrameLayout 0.1.0, which redraws its content through intermediate bitmaps. The replacement draws placeholders directly with a reusable gradient. Animation redraws are limited to approximately 30 per second, stop when hidden, and respect disabled system animations. Redundant measurements of unchanged content and hidden overlays are also skipped.

The change preserves component dimensions, operation selection, and the history loading dialog.

## Measurements

Android FrameMetrics samples exclude the first frame of each window. Draw P95 measures `DRAW_DURATION`, not total frame latency. Lower values indicate less drawing work.

| Scenario | Before: draw P95 | After, run 1 | After, run 2 |
| --- | ---: | ---: | ---: |
| Operation switching | 22.72 ms | 3.11 ms | 1.96 ms |
| Profile skeleton | 6.37 ms | 0.25 ms | 0.26 ms |
| Summary skeleton | 7.53 ms | 0.25 ms | 0.20 ms |

Skeleton drawing time decreased by approximately 96–97%. Whole-process PSS during the summary scenario was 155,396 KB before, 102,829 KB in the first optimized run, and 115,991 KB in the second. PSS varies between runs and is not a maximum-memory guarantee.

Total frame latency still exceeds the 16.67 ms budget on this emulator. A control window containing only one animated 100×100 pixel square also recorded 89.07 ms total-frame P95, with all sampled frames exceeding the budget. These measurements therefore do not establish that the app sustains 60 fps. Physical-device validation, preferably using a release build, remains necessary.

## Reproduction

`UiPerformanceTest.measureStatsRendering` switches operations 24 times, then exercises sustained profile and summary skeleton animations with scrolling. The final run also measures the minimal animated control. The `perfLabel` instrumentation argument determines the JSON filename written under the app's external-files `performance/` directory.

After building and installing the application and instrumentation APKs:

```text
adb shell am instrument -w -r -e perfLabel verification -e class devpaul.business.piensarapido.UiPerformanceTest devpaul.business.piensarapido.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/devpaul.business.piensarapido/files/performance/verification.json
```

- `before-1.json`: original bitmap-based implementation.
- `after-1.json`: equivalent workload using the optimized implementation.
- `after-2.json`: repeated measurements after functional tests, including the animated control. Additional warm-up can affect these measurements.

The benchmark collects metrics and verifies that render samples were obtained. Passing it does not certify a 60 fps target. It does not write synthetic scores to Firebase.

## Verification

The debug application and instrumentation APKs build successfully. Unit tests cover result aggregation, legacy values, score formatting, and operation-to-collection mapping. Instrumentation tests cover operation selection, history outcomes, navigation, light and dark themes, and stable skeleton dimensions during loading.
