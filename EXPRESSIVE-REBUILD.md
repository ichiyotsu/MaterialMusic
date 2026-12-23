# MaterialMusic Expressive presentation rebuild

This branch replaces the launch entry point with a new presentation root. It does not rename the app or replace Media3, source clients, data models, libraries, preferences, or playback service.

## Implementation
- Native Material 3 Expressive Scaffold/top app bar and HorizontalFloatingToolbar with scroll-driven collapse; no fixed bottomBar or old TokiMusicApp root.
- Native primary Home, Explore, Library; existing real data flows and play commands.
- Native artwork-led player with album-derived palette, native wavy seek track, play/pause, next/previous, shuffle, repeat, favorite, queue modal, synced lyrics.
- Player notifications open the new player. Native secondary artist/album/playlist detail, settings landing, native More, lyric controls, onboarding and song action sheets. Search results/filter, Mix, stats/level, local import and download status are now native presentations over the original data; advanced account/profile/storage/login and together-listening retain explicit routes to operating functionality. Those retained adapters remain a migration task; no claim that every screen is rewritten.

## References
- https://github.com/PixelPlayerHQ/PixelPlayer and https://github.com/PixelPlayerHQ/PixelPlayerOSS (GPL-3.0-or-later): observed official screenshots and public module structure only; no copied code/assets. PixelPlayerOSS is offline/self-hosted-oriented, unlike MaterialMusic's existing account-based sources.
- https://developer.android.com/reference/kotlin/androidx/compose/material3/HorizontalFloatingToolbar.composable
- https://developer.android.com/reference/kotlin/androidx/compose/material3/LinearWavyProgressIndicator.composable
- https://github.com/android/compose-samples/tree/main/Jetcaster

Remaining: replace explicitly retained secondary adapters, verify wide devices, test actual playback and UI on-device; no release from this branch. See M3E-COMPLIANCE.md for the per-page and accessibility audit.

The reference-driven Home/Explore design pass adds responsive native artwork cards with album-derived color, a real daily-provider playlist block, time-of-day greeting, actual genre chips, a decorative record-style Mix, and monthly-memory rails. New on-device queue history saves up to six distinct actual played queues, replays available tracks, and supports removal; empty history is not fabricated. No networking or cloud synchronization was added for this history.
