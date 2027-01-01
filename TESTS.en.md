# Tests — Gesture Search

## Automated technical tests

### Unit tests (JVM, no device)

| Class | What it checks |
|-------|----------------|
| `GlyphSegmenterTest` | Grouping close strokes, closing a glyph after a pause, exact pause bound, draining with `take()`. |
| `GestureClassifierTest` | Left swipe (delete), up swipe (space); right swipe and horizontal left→right stroke kept as glyph; down swipe, short, curved or slow stroke kept as glyph. |
| `SearchEngineTest` | Case/accent/punctuation normalisation, label normalised once at creation, multiple glyph interpretations, prefix > word start > contains, frequency then alphabetical, space-separated words, empty query, unknown glyph, result limit, ML Kit candidate extraction (letters and letter groups), contact number label display, messaging URI construction and normalised number priority, cancelled search stopping early, multiple letters without pause as one string, alias search (raw or already normalised), learning promotes corrected candidate (letter or word) while keeping the original top ML Kit candidate, long ambiguous query without combinatorial blow-up, handwriting confusions O↔0, I↔L↔1, S↔5, B↔8, Z↔2, G↔Q↔6↔9, bold highlight ranges (accents, confusions, letter groups, punctuation). |
| `SettingsBackupTest` | Pause 10 ms steps and 200-1500 ms bounds, stroke width 0.5 dp step, writing language uniqueness/consistency, full settings round-trip, partial backup/restore by parts (settings, aliases, usage, learning, exclusions), backward compatible old backup, whitespace/comments tolerance, bounded file reading, rejection of incomplete, out-of-range, invalid boolean/theme/unsupported writing language/app-language/part/usage/learning/exclusion entries. |
| `ModelManagerTest` | Human-readable model sizes with locale and units (Mo/Ko/o, MB/KB/B). |
| `ChangelogTest` | Reading `## x.y` versions and `- ...` lines, ignoring text outside versions. |

### Instrumented tests

`SmokeTest` launches `MainActivity` with `ActivityScenario` and checks it does not finish immediately. `UiFlowsTest` (Compose UI) checks default onboarding, alias dialog save/exclude/reset usage, settings model-preparing state and ready state (total size + Delete button). `SettingsStoreTest` checks deleted-model language persistence across two `SettingsStore` instances. `UsageStoreTest` checks resetting a usage counter.

Command: `.\gradlew.bat :app:connectedDebugAndroidTest --console=plain` (device or emulator connected; on this machine use headless `Pixel_Test` on port 5556 with `ANDROID_SERIAL=emulator-5556`). Espresso/runner test versions are pinned to recent alphas to stay compatible with API 37 (Espresso 3.5 fails on `InputManager.getInstance`).

Command:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

HTML report: `app\build\reports\tests\testDebugUnitTest\index.html`.

### Build checks

| Test | Command / criterion |
|------|--------------------|
| Debug build | `.\gradlew.bat :app:assembleDebug --console=plain` → `BUILD SUCCESSFUL`, APK `app\build\outputs\apk\debug\app-debug.apk` and dated copy `GestureSearch-<version>-debug-<date>.apk`. |
| Release build (R8) | `.\gradlew.bat :app:assembleRelease --console=plain` → R8 + resource shrinking, APK `app\build\outputs\apk\release\GestureSearch-<version>-release-<date>.apk`; check on device that manifest keeps tile service, shortcut and single widget, and that the app starts without WorkDatabase_Impl crash (`<init>()` kept in the release dex). |
| Signatures | `apksigner verify --print-certs`: debug signed with `CN=Android Debug` (local debug key), release signed with the release key `CN=Jean-Cyril Poiraud, OU=Gesture Search` (`gesturesearch-release.keystore` + `keystore.properties`, git-ignored); different digests. Missing `keystore.properties` makes `packageRelease` fail explicitly. |
| Automatic version | `version.properties` (`versionCode`, `versionName`, `sourceHash`): hash of `app/src/main` + `app/build.gradle.kts` changes → minor version + `versionCode` incremented once per evolution (like PressIA), kept while the increment is uncommitted; commit the file with the evolution. |
| Lint | `.\gradlew.bat :app:lintDebug --console=plain` → no blocking error. |
| Manifest | Only `READ_CONTACTS` and `CALL_PHONE`; `LAUNCHER`/`tel`/`smsto` and messaging package queries; `allowBackup=false` + `dataExtractionRules` (cloud excluded, device-to-device transfer allowed) + `fullBackupContent` (`backup_rules.xml` excluding all); assistant activity, tile service, single resizable widget provider. |
| Compatibility | minSdk 26, targetSdk 37, API calls guarded (`RoleManager` 29+, `ACTION_DATA_USAGE_SETTINGS` 28+, tile PendingIntent 34+). |

### Device / emulator technical checks

- Clean install, first launch online then offline: model still works offline.
- Airplane mode on first launch: "Model unavailable" shown, no crash.
- Rotation / process death: restart without crash, settings persist.
- `adb logcat`: no unhandled exception while drawing, changing settings, actions or backup/restore.
- Memory after 30 letters in a row: no visible leak (Profiler).
- `adb shell dumpsys shortcut` / `cmd shortcut`: static shortcut present; single orange widget and Quick Settings tile available.

## Manual functional tests

### Engine and input

| ID | Steps | Expected |
|----|-------|----------|
| F-00 | Open the app. | Results occupy the top; handwriting area at the bottom under a divider, with spacing between title and first result and small result icons. |
| F-00b | Scroll the list, add a letter or clear. | List returns to top. Title reads "Write to find (contact, app or setting)" and adapts when a category is unchecked. |
| F-00c | Look at result rows. | Contact shows photo (or initial), app its icon, setting a gear icon; icons are smaller than before. |
| F-01 | Launch online and wait. | "Preparing model…" then "Write to find (…)". |
| F-02 | Draw an "A". | Letter appears in query, scored candidates appear, results filter. |
| F-03 | Draw an "i" in two strokes quickly. | One glyph recognised as "i". |
| F-04 | Draw several letters without pausing (e.g. "bonjour"), stop. | Recognised as one string, displayed in query, search filters on it and its candidates. |
| F-04b | Draw a letter, wait less than pause, draw another. | Both recognised together; with a longer pause they stay separate glyphs. |
| F-05 | Swipe left in drawing area. | Last letter deleted. |
| F-06 | Draw a horizontal stroke left to right. | Treated as handwriting (does not clear query). Clear-all uses the Clear button. |
| F-07 | Swipe up or tap "Space". | One space added (never two in a row). |
| F-08 | Tap "Clear". | Query, candidates and pending strokes cleared. |
| F-09 | Tap header buttons (gear/help). | No stray stroke drawn. |

### Adjustable pause (10 ms steps)

| ID | Steps | Expected |
|----|-------|----------|
| F-09a | First launch (or reset settings). | Welcome dialog asks pause (Short 350 ms / Medium 500 ms / Long 650 ms) and categories (all checked by default), noting choices remain editable in settings. |
| F-09b | Pick "Long", uncheck "Apps", confirm. | Pause saved at 650 ms, Apps category off (no apps listed), dialog not shown again. |
| F-10 | Open Settings (gear), drag slider. | Value changes in 10 ms increments, 200–1500 ms; tap and drag both work. |
| F-11 | Set 300 ms, draw two letters ~400 ms apart. | Glyphs split from ~300 ms. |
| F-12 | Set 1500 ms, draw two letters ~900 ms apart. | Grouped in one glyph. |
| F-13 | Restart app. | Pause kept. |

### Theme, app language and model

| ID | Steps | Expected |
|----|-------|----------|
| F-20 | Choose "Dark". | Whole UI switches immediately (dialogs, system bars, canvas). |
| F-21/22 | Choose "Light" / "System" and toggle system theme. | UI follows immediately. |
| F-23 | Restart app. | Theme kept. |
| F-24 | Choose another handwriting language (e.g. English US). | New model prepared, current query cleared, recognition in new language. |
| F-25 | Choose "Same as app". | Model follows app language (or system if system). |
| F-25b | Look at "Handwriting language" section. | "Model in use: … (tag)" shows actual model language, e.g. Français (fr-FR). |
| F-25c | Open settings. | "Search categories" right after "Pause between two letters"; visible scrollbar follows scrolling. |
| F-63b | Choose App language English, then French. | Whole UI including dialogs switches immediately; with "Same as app", that language's model is prepared/downloaded and "Model in use" reflects it. |

### Search and ranking

| ID | Steps | Expected |
|----|-------|----------|
| F-26 | Draw "ma" with contact "Marc" and app "Maps". | Both appear, prefix before contains. |
| F-27 | Search "elise" for contact "Élise". | Found despite accent. |
| F-28 | Open a result several times, search again. | Rises before same-priority items. |
| F-29 | Draw ambiguous glyph (e.g. A/H). | Results for all plausible letters proposed. |
| F-29b | Draw "o" / "i" and search. | "o" also finds 0; "i" also finds l and 1; also S↔5, B↔8, Z↔2, G↔Q↔6↔9. |
| F-30 | Disable "Apps", search an app. | App no longer appears; re-enabling restores it. |

### Actions, exclusions and aliases

| ID | Steps | Expected |
|----|-------|----------|
| F-31 | Tap "Call" on a single-number contact without phone permission. | Permission asked; if denied dialer opens with number; drawn query is cleared. |
| F-32 | Tap a contact name. | Android contact card opens; back to search with query preserved. |
| F-32b | With permission, tap "Call" on a single-number contact. | Call starts directly and drawn query is cleared. |
| F-33 | Tap "Call" on a multi-number contact. | Number chooser with Android label (Mobile, Work…), then call; Message lists each number with label and offers SMS and all installed apps (wrapped onto lines, Telegram/Snapchat visible); after action query is cleared. |
| F-33b | Tap header buttons. | Gear opens settings; help icon opens explanation dialog. |
| F-34/35/36 | Tap Message / app / setting. | SMS app, app, matching Android settings open (Message lists installed messaging apps when present; Snapchat copies the number and toasts; query cleared after call/message choice). |
| F-37 | Deny contacts permission at first launch. | No contacts shown, apps/settings work, no crash. |
| F-65 | Long-press a result, set alias, save. | Alias appears under name, searchable by alias, kept after restart. |
| F-66 | Long-press item with alias, remove alias. | Alias gone, no longer found by alias. |
| F-70 | Open "Alias list" in settings, edit then delete an alias. | All aliases listed with their item; Edit saves, Delete removes, search follows. |
| F-71 | Long-press a result, "Exclude from searches"; then Settings, tap "Exclusion list" (below "Alias list"), "Restore". | Exclusion dialog opens on tap; item is listed and returns to search after Restore. |
| F-71b | Open a result several times, then long-press and "Reset usage to zero". | Opening counter for this item is cleared (frequency ranking resets); alias, exclusion and learning untouched; button hidden if never opened. |
| F-74 | Draw a letter while a previous recognition updates the results. | Ink stays visible under the finger and the full letter is recognised (gesture not interrupted). |

### Backup / restore

| ID | Steps | Expected |
|----|-------|----------|
| F-40 | Tap Back up, choose items, confirm and pick file. | Checkbox dialog appears first; file `gesture-search-settings.txt` contains only selected parts (header `# parts=…`). |
| F-41 | Change data, tap Restore, choose items and file. | Checkbox dialog appears first; only selected parts present in file are restored. |
| F-42 | Restore invalid file. | "Invalid settings file", settings unchanged, no crash. |
| F-43 | Restore key/theme-only old backup with Settings selected. | Accepted, new fields default. |
| F-44 | Cancel file picker. | No change, no error toast. |
| F-45 | Restore pause 200/1500; 199/1501 rejected. | Bounds handled exactly. |
| F-46 | Tap "Clear usage history". | Confirmation dialog; Cancel keeps data, Clear empties history (toast) and ranking returns alphabetical. |
| F-47 | Uncheck some parts in Back up / Restore. | Only checked parts written/restored; file missing chosen parts shows "None of the selected items are in this file". |

### P1 and access

| ID | Steps | Expected |
|----|-------|----------|
| F-60 | Set stroke width to 10 dp, draw. | Thicker stroke, value persists. |
| F-61 | Open offline model section when ready. | Size displayed, only "Delete model" offered (no Download). |
| F-62 | Tap "Delete model", then restart the app. | Size drops, main says "Model deleted", recognition stops; after restart deleted state remains without automatic download; section shows "Download". |
| F-63 | Tap "Download" online. | "Preparing model…" then home title, recognition works again. |
| F-63c | Open settings. | "Alias list" and "Exclusion list" first and separated; light separators between blocks; scrollbar flush right; thin pause/stroke sliders functional. |
| F-64 | Tap another candidate than best. | Query uses chosen candidate; later similar recognition ranks it first. |
| F-67 | Switch system/system app language to English. | Whole UI including dialogs shows English; changelog in English. |
| F-68 | Add the single "Search" widget, resize 1×1 → 2×1, tap it. | Only one widget offered, orange gradient matching icon, tap opens search. |
| F-69 | Back up with all parts selected, change everything, restore. | All returns: settings, aliases, frequency ranking, learned candidate, exclusions. |
| F-73 | Look at spacing under title and result icon size. | Gap between title and first result; smaller icons (32 dp). |

### Version and changelog

| ID | Steps | Expected |
|----|-------|----------|
| F-50 | Open settings. | Current version (e.g. "v0.35") shown top right on the "Settings" title line, smaller size. |
| F-51 | Tap version. | Changelog opens listing all versions from current down to 0.1 with changes, in French or English according to app language. |
| F-63d | Delete model or start offline, then look at the drawing area. | Shows "The handwriting model was deleted / is unavailable" and an underlined "Download model" link; Space/Clear buttons are hidden. Tapping the link restarts preparation/download and recognition works again. |
| F-80 | Open the app. | The divider between results and the drawing area is a 4 dp orange gradient band (icon background colours). |
| F-79 | Draw the stem of a "B", lift, put the finger down for the first bowl and hold longer than the pause before moving. | Search does not fire while the finger is down; it waits for release and recognises both strokes together. |
| F-75 | Open "Exclusion list" with an excluded contact, app and setting. | Each row shows its category under the label: Contact, App or Setting. |
| F-76 | Open settings and look at the App language and Handwriting language fields. | Bordered fields with label, value and arrow; opened menu ticks the selected option. |
| F-77 | Draw a letter and look at spacing between query and candidate corrections. | Spacing halved; candidates compact and clickable. |
| F-78 | Search "o" or "i" and look at results. | Matching letters/digits are bold, including 0 for o, l/1 for i, accents and aliases. |
| F-52 | Close changelog then settings. | Back to search without losing query. |
| F-53 | Long-press app icon. | "Search" shortcut visible and works. |
| F-54 | Add Quick Settings tile and tap it. | App opens on search screen. |
| F-55 | Tap "Set as assistant" (Android 10+). | System role dialog; if accepted button disappears. |

## Not covered today

- No end-to-end Compose UI tests (drawing/ML Kit, real contacts, SAF, widget/tile, calls); main dialogs and startup are covered by instrumented tests.
- No real-instrument recognition test (quality depends on handwriting and ML Kit model).
- P2 not implemented (see `FEATURES.md`): IME, launcher, finger scrolling while drawing, advanced contact profiles, accessibility.
