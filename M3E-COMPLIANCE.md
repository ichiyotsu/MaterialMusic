# MaterialMusic design review — Expressive rebuild
Status is based on code and actual CI, not on a promise of visual or full accessibility compliance.
The app pins AndroidX Material3 1.5.0-beta02; prefer its resolved signatures and defaults.

## Authoritative sources
- [Google Material 3 Expressive foundations](https://m3.material.io/get-started), [motion](https://m3.material.io/styles/motion), [typography](https://m3.material.io/styles/typography/overview/), [color roles](https://m3.material.io/styles/color/the-color-system/), [buttons](https://m3.material.io/components/buttons/)
- [Android Material3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3)
- [Android accessibility guide](https://developer.android.com/design/ui/mobile/guides/foundations/accessibility): scalable type, text and non-text contrast, 48dp interactive targets, labels and alternatives to gestures.
- [Android adaptive layouts](https://developer.android.com/develop/ui/compose/layouts/adaptive)
- [AndroidX floating toolbar](https://developer.android.com/reference/kotlin/androidx/compose/material3/HorizontalFloatingToolbar.composable), [wavy indicator](https://developer.android.com/reference/kotlin/androidx/compose/material3/LinearWavyProgressIndicator.composable), [slider](https://developer.android.com/reference/kotlin/androidx/compose/material3/Slider.composable).
- [Official Androidify](https://github.com/android/androidify) and [official Jetcaster](https://github.com/android/compose-samples/tree/main/Jetcaster); [community Catalog](https://github.com/meticha/material-3-expressive-catalog) is a demonstration, not the standard.
- Read-only community skill cross-checks: [M3E-Skills](https://github.com/mfskys/M3E-Skills) (Apache-2.0), [android-design](https://github.com/charliesbot/android-design), [material-skill](https://github.com/gdlbo/material-skill). These are not official Google publications. No code, assets, scripts, fonts, or skill text copied or installed. Advice checked against official docs and compiled library. PixelPlayer and five user-supplied screenshots are visual references only. The source photographs and artist artwork were not copied; cards use actual provider/local data. No history or mood classifications are invented.

## Original implementation rules
1. One primary action per area; typography and whitespace first, one emphasis-bearing surface and low tonal surfaces for repeated rows. No decorative glass or unnecessary elevation.
2. Native controls with semantic, paired color roles and native ripple/focus; no manually drawn simulated controls. Artwork is not an interactive control. Use shape differentiation and Emphasized typography on primary headlines.
3. Dynamic wallpaper color when enabled, and album-art derived Material color roles within playback/detail content; verify contrasting onColor roles in light/dark and high font scale. Preserve reduce-motion preference. The primary play toggle uses native shape morph rather than a hand-built canvas.
4. Keep system bar insets, scrolling and focus. Floating navigation is a native collapsing toolbar, not a fixed footer. Explicit menu/reopen action, accessible labels, system Back and notification/player entrypoint.
5. Native SliderState for pointer/keyboard seek, WavyProgressIndicator track with duplicate semantics removed. No fake progress. Actual durations and state. User-selected lyrics controls and offset update actual display.
6. Group related settings and exclusive choices with native controls. Secondary account/backend forms stay operational while replacing presentation, not deleting features or inventing functionality.

## Per-page inspection
| Screen | Current component choice / evidence in source | Status / follow-up |
| --- | --- | --- |
| Root navigation | Scaffold/TopAppBar, native HorizontalFloatingToolbar/FAB with vertical nested-scroll collapse and selectable icons; MotionScheme, insets, back stack | Source-implemented; test scroll/accessibility/large fonts on device |
| Home | time-based greeting, artwork-derived horizontal Quick Picks, Mix hero, true provider daily cards, local queue-history replay/delete, monthly records and recent playback | native, empty sections omitted; device visual review pending |
| Explore | emphasized headings, actual genre FilterChips, horizontal Quick Picks and large+small Speed Dial cards, record-like Mix decoration, actual playlist/charts/memory rails | native; actual source metadata, no invented moods; verify empty/no-source states |
| Library | FilterChip categories, tonal ListItem rows, playback, shuffle, artist/album/playlist routes | native; tablet grid vs list, sorting and offline import through adapter remain |
| Player | MaterialExpressiveTheme album palette, native controls including shape-morph play toggle, Slider with WavyProgressIndicator track, native queue modal | native; verify real audio, drag, queue and small/wide windows |
| Lyrics | current line highlight, translation/romanization, word timing + offset and native seek, app settings honored | native; manual TalkBack, high font size, offset/seek accuracy pending |
| Song actions / More | native ModalBottomSheet, native ListItems and switches; actual favorite/add/remove/download/album info callbacks | native; verify long lists, disabled source and nested actions on device |
| Artist / album / playlist | native detail list and palette, album grid, real data/blocked source guard/play, follow confirmation, download status | native; account-source operations, downloading, scrolling need testing |
| Settings landing | native TopAppBar, grouped tonal ListItems, native routes; about brand retained | native landing, native profile top bar, source ListItem/Switch, native account forms/buttons preserved; some legacy advanced settings layout and login WebView remain |
| Search | official ExpandedFullScreenSearchBar, InputField, native results/history; source/filter integration retained | native overlay and results for all four filters; wide/docked behavior and logged-in QA remain |
| Onboarding | native step progress, Switch and Button, semantic heading, safe insets; source and appearance callbacks preserved | native; test first install/skip and large fonts |
| Mix | native tonal hero, Button, FilledTonalIconToggleButton, ListItem, DropdownMenu; actual play mode, favorite and artist routing | native, provider regression pending |
| Stats and level | SegmentedButton, native time/account totals, ListItem, LinearWavyProgressIndicator; retain real line-chart/Treemap data visualization drawing | native navigation, rows and level; chart canvas retained for data visualization, screen-reader alternate data review pending |
| Offline import/download status | native import and folder controls, progress, ListItem song rows; native ModalBottomSheet; actual MediaStore/SAF permission and import state preserved | native primary presentation; verify permissions, failures and actual file playback |
| Together listening | actual existing panel reached via native player More | adapter remains; retain actual account invitations and session flows |
| Advanced settings and login | actual source/provider sign-ins, native buttons and switches, source and profile entry layouts, native top bar; no obsolete layout editor in expressive root | legacy advanced account, storage, profile editing and WebView flows remain partly adapted; do not claim full migration |

## Verification gates
- Unit test + Debug build and actual MainActivity entrypoint check. No release from this branch.
- Android 17 emulator screenshot/smoke when available: startup/onboarding, Home, library, player route, collapse and Back, logcat crash inspection.
- Manual regression: logged-in NetEase/QQ search/playlists/favorites; local permission/import; real playback/notification/seek; lyrics word timing; portrait/landscape; 1x and 1.5–2x font scale; light/dark/Dynamic Color; TalkBack keyboard/gesture accessibility. Do not mark passed until observed.
