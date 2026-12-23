# MaterialMusic design specification — reference review
Android-first, listening and discovery for a person who wants album art and instant playback to lead. The interface is expressive and low-density at discovery, scan-dense in the library. Data and controls must correspond to a real provider or local collection.

## Design and review method
- Inspect the actual screen at a phone width first. Rank one main job per region: discover/play, inspect a library, or adjust settings. Keep action/typography/shape/spacing subordinate to that job.
- Mirror test: remove the app name and artwork. Home must still be recognized by a free, large greeting and horizontal cover pairs; Explore by its rounded color header and pills; Library by its split selection and dense single-column content; Settings by a calm, connected list and prominent search. A generic top bar and evenly sized cards everywhere fail.
- Reference geometry: a compact 16dp margin, larger 30–34dp between discovery sections, 8–12dp within sections; horizontally scrolling cover pairs each approximately 46% of content width. Do not use equal emphasis everywhere. Controls use AndroidX Material3 role colors and native shape/state/motion, not drawn impostors. Native theme provides emphatic typography; no unlicensed typeface or reference art.
- Dark background is nearly black with neutral M3 tonal containers; default green seed, custom/dynamic color choices honored. Album cards and mini-player derive accents from real artwork. Light theme stays paired. Check legibility and 48dp native interaction targets; verify text scaling, narrow screen, orientation, system bars, back, loading/empty/error, and source permission flows before approval.
- Do not fabricate playlist genres, history, identity, artwork, or recommendations just to fill a sample. On wider screens reveal more cards within width limits rather than stretching every item.

## Six-image audit after Test.2
| Reference | Test.2 observed source difference | Implemented structural correction | Remaining verification |
|---|---|---|---|
| Home scrolled | Conventional wide TopAppBar; daily content ordinary rows; history plain cover | Standalone brand pill and 3 circular actions; large daily gradient and full-row button; history split count/angled actual covers and start song/time/replay/delete | Actual network recommendations and populated history visually |
| Explore 1–2 | Header too small; generic filters; one equal card list | Rounded themed title panel with independent actions; large capsule filter chips; 46% large artwork cards; personalized playlist rail with title band from actual provider data | Actual service metadata may not supply mood-specific playlists; never invented |
| Home top | Card-contained Mix and small greeting | Large greeting, substantial whitespace, two-line independent Mix heading with oversized round Shuffle; tall angled cover stack | Source-dependent artwork and typography proportions on device |
| Library | Small top chip row and generic list | Themed split selector, real section menu, page indicator, separate actions; rounded body surface; working list/grid/title sort, larger song cards, preserved import and details | Width at 320dp, sorting/grid and unavailable-source states |
| Settings | Generic TopAppBar, flat icons | Round back, prominent title, functional native search, real profile/avatar, tightly connected surfaces with role-colored circular icons; playback-only footer | Login/profile edit and secondary forms still retain production implementation |
| Shared footer | Narrow mini and small nav/FAB | Full-width album-colored pill with native play morph, 3 playback controls; three native toolbar icons and independent search FAB | System gesture inset, overlay, scroll collapse, accessibility |

## Sources actually read
- [Google layout basics](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-basics), [native SplitButton](https://developer.android.com/develop/ui/compose/components/split-button), [floating toolbar API](https://developer.android.com/reference/kotlin/androidx/compose/material3/HorizontalFloatingToolbar.composable): layout regions, semantic control APIs and native state.
- [android-design](https://github.com/charliesbot/android-design): hierarchy, restrained emphasis, role colors and adaptive containment.
- [mobile-design](https://github.com/RubenGlez/mobile-design): reference/mirror critique, product truth, edge cases and render-based verification.
- [m3-expressive-skill](https://github.com/sanikantv/m3-expressive-skill): public APIs against the project's pinned 1.5.0-beta02, not guessed API names.
- [material-skill](https://github.com/gdlbo/material-skill): task/containment/role/spacing review.
Only documentation was read. No external skill or installer ran. This document contains original implementation decisions, not copied skill text. The supplied screenshots are references, not bundled assets. Real emulator screenshots and manual QA are distinct from successful compilation.
