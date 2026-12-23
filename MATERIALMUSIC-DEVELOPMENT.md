# MaterialMusic — isolated Android development

Base: TokiMusic Test.23, commit cf000c1c6bca837c898fe2a438e7db1730371487.
Separate application ID: com.ichiyotsu.materialmusic, version 0.1.0-dev.
No TokiMusic credentials or releases may be used by MaterialMusic. Upstream pushing disabled.
Media playback, local media library, search, song metadata, lyrics, playlists and source clients kept intact.
Migration phase 1: actual Compose MaterialExpressiveTheme, native typography and semantic surfaces, ShortNavigationBar, filled/tonal icon buttons, Switch, Slider, AlertDialog.
Remaining migration: audit each page and remove remaining bespoke layout gestures, transitions, sheets, toolbars and Haze compatibility wrappers. Replace player transport and menus with real expressive counterparts; validate phone, tablet, dark/light and large font.
Build required against pinned androidx.compose.material3 1.5.0-beta02 before upgrading dependency; verify actual APIs against AndroidX. This is not yet a finished MD3E-only app. No release performed.

Design sources: https://m3.material.io/components/ ; https://developer.android.com/develop/ui/compose/designsystems/material3 ; https://github.com/android/androidify ; https://github.com/android/compose-samples ; https://github.com/meticha/material-3-expressive-catalog .

Phase 2: native previous/play/next transport buttons, icon toggle buttons, unmodified seek-state logic with native Slider thumb, native SegmentedButton and DropdownMenu; route animation specs through AndroidX MotionScheme.expressive() and eliminate direct hazeBlur calls.
Validation: XML app names and package/signing isolation checked; git diff --check passed. No changes in data/service/shared playback or upstream workflows. No Android SDK or Gradle cache on cloud computer, so APK / instrumentation / runtime testing remain outstanding. Remaining custom page geometry, layout/state animations, explicit Toki typefaces and non-native popup/sheet wrappers still need screen-by-screen migration.

Phase 3: shared native ModalBottomSheet for player More, Mine, song actions and Listen Together; native settings and song ListItem with preserved routing, disabled status, long-press callbacks, source badge and trailing controls; native top-bar icon buttons; native ExpandedFullScreenSearchBar + SearchBarDefaults.InputField and search history ListItem. Search query, filters, submitted results and local-mode prohibition are retained. Phone-first full-screen search still needs Pad docked adaptation; parent panel navigation remains available via native back action.
Checked API reference and AndroidX implementation for ListItem overloads, SearchBarState/InputField, and unified SheetState API. Native runtime and exact pinned artifact compilation still unverified; no emulator started. Remaining migration includes playlist/artist album cards, app-specific player and lyrics gesture layout, continuing settings and adaptive navigation review.
