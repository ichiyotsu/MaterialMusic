# Metadata migration and provider boundary

The GPL native PixelPlayer derivative retains its Home, Search, Library, settings, playback, Media3, local-file scanning and native playlist import architecture. The previously released MaterialMusic Test.2 remains separate.

## Import a user-owned metadata backup

1. Obtain your own exported version 1 playlist metadata JSON file. Do not share credentials or sign-in cookies, and do not point the script at private account storage.
2. Run `python convert_toki_playlist_backup.py backup.json new-output-folder`.
3. Use the GPL candidate Library's native playlist import with each generated CSV. Review candidate matches against files you already own and have granted access to. Unmatched rows remain unmatched; no remote source is fetched.
4. The CSV includes only title and artist; the report lists missing titles. The output is intended for the native playlist importer, not for opening as a spreadsheet.

Run synthetic regressions with `python -m unittest -v test_converter.py`. No real track, lyrics, API request, recording, credentials or audio fixture is needed.

## Provider migration scope

- Keep the source identity namespace separate; never map arbitrary remote IDs to local file paths or playable URLs.
- Metadata search/recommendation and user-authorized provider login require a documented, permitted API. Existing QQ/NetEase adapters are not silently transplanted. No scraping, protected audio reconstruction or download.
- Resolve playback only through user-granted local content URIs or authorized provider access explicitly available to the user. Handle missing access as unavailable instead of applying fallback media.
- Match only local imported tracks when restoring old playlist structure; do not migrate auth credentials, provider signatures, history or account settings.
- UI additions use native PixelPlayer presentation/navigation and MD3E components, not a second imitation UI. Each provider adapter needs separate contract tests with synthetic metadata and clear offline error states.
