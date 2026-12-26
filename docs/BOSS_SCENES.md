# Full-height boss scenes

Boss battles use the complete, naturally composed backgrounds supplied in `docs/stitch_redise_o_ui_piensa_r_pido/background/`. Each phase has its own scene; the character, ground, lighting and environment are already integrated in the source image. Normal gameplay and result screens retain their original system bars and layout.

`BossSceneView` draws a continuous full-window scene with a uniform camera transform. `BossArt` identifies the essential character region in each source image. The camera fits that region between the actual HUD and question card, keeping its center aligned with the available arena. Wings and peripheral effects can extend beyond the display. Feathered image edges blend into soft ambient colors sampled from the same scene; a dark gradient maintains legibility behind system bars and the lower controls without stretching the character or repeating its silhouette. The subtle camera pulse respects system animation settings and leaves a safety margin around the character region.

## Source assets

Source files are copied unchanged from each `background/modo_reto_jefe_*/images/image_1.png` into `app/src/main/res/drawable-nodpi/boss_battle_<name>_phase<phase>.png`. The `screen.png` mockups are references only; no interface is baked into the runtime artwork. Original map and level-detail artwork remains available through `QuestArt`.

| Resource name | Phase 1 source suffix | Phase 2 source suffix |
| --- | --- | --- |
| sumatron | final_sumatron | final_fase_2 |
| minus | minus_fase_1 | minus_fase_2 |
| multiplex | multiplex_fase_1 | multiplex_fase_2 |
| divisor | divisor_fase_1 | divisor_fase_2 |
| voltrix | voltrix_fase_1 | voltrix_fase_2 |
| caosion | caosi_n_fase_1 | caosi_n_fase_2 |
| aureon | ureon_fase_1 | ureon_fase_2 |

## Compact controls

During boss fights, the operation card uses 12 dp vertical padding and a 48 dp minimum operation area, with 28–32 sp text. The redundant lives badge is hidden because the header already displays hearts. Answers keep 20 sp text and 56 dp touch targets, with the existing colors and raised edges. Regular levels and results retain their original dimensions. Larger text can expand the content and scroll rather than being clipped or shrunk below legible sizes.

## Verification

`BossSystemBarsTest` exercises all seven bosses in both phases and captures fourteen screenshots. It checks full-window scene bounds, character centering and prominence, separation from the HUD and question card even during the pulse, legible operation text, safe answer buttons, transparent boss system bars and restoration after results and retry. The fixture restores player progress and the global animation setting.

Run `:app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug`, then run `devpaul.business.piensarapido.BossSystemBarsTest` through AndroidJUnitRunner. Capture files are saved in the app's external files directory as `boss-<world>-phase-<phase>.png`; review copies are kept locally under `.codex/captures/bosses-composed/`.

Build and lint passed. On the Android 16 Pixel 8 Pro emulator, the 1344 × 2992 run passed the complete boss regression and all four `ChallengePlayDesignTest` cases (five tests). A shorter 1080 × 2160 viewport at the same 480 dpi passed the full boss regression again. Each viewport produced fourteen real device screenshots. Progress, animation scale and the temporary display override were restored. Local review artifacts include `index.html`, `overview.png`, full-resolution captures and paired phase images; the shorter display's captures are in `compact/`.
