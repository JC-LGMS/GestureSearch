# Changelog

## 0.35
- Updated in-app help (contact card on tap, Call/Message buttons and apps, long-press alias/exclusion/usage reset); build and test documentation refreshed.

## 0.34
- Long-press on an already opened result: new "Reset usage to zero" button clears its opening frequency counter (aliases and exclusions untouched).

## 0.33
- Tapping a contact's name opens its Android contact card; "Call" and "Message" buttons keep direct actions (call, number and provider chooser).

## 0.32
- Message chooser: installed providers (SMS, WhatsApp, Signal, Telegram, Snapchat) wrap onto multiple lines (`FlowRow`) instead of being hidden off-screen in a horizontal scroll; Telegram and Snapchat remain visible.

## 0.31
- Added icons for Call and Message actions, number chooser, and messaging providers (SMS, WhatsApp, Signal, Telegram, Snapchat).

## 0.30
- After a call or choosing a messaging provider (SMS, WhatsApp, Signal, Telegram, Snapchat), the drawn query and candidates are reset for the next search.

## 0.29
- Deleted model: deletion is remembered across restarts (no automatic re-download until explicit Download tap).
- Pending call kept across screen rotation during phone permission request.
- Settings: sliders use a local draft saved on release (no catalog rebuild/prefs write on every step); backup export moved off main thread.
- Contacts: reload via `ContentObserver` (contacts) and package broadcast (apps/messaging) instead of full reload on every resume; contact photos downsampled in LRU cache.
- Single source for writing languages, aliases normalised once per version, added unit/instrumented tests (`SettingsStoreTest`, settings ready state).

## 0.28
- Automated instrumented tests: startup smoke test (`SmokeTest`) and Compose UI dialog tests (`UiFlowsTest`: default onboarding, alias save/exclude, settings model-preparing state), run on an API 37 emulator.

## 0.27
- Search optimisation: labels normalised once at load time, alias/usage/exclusion snapshots reused between queries, fast ASCII normalisation for highlighting.

## 0.26
- Privacy: cloud backup fully excluded on Android 12+ (`dataExtractionRules`), device-to-device transfer deliberately allowed.
- Messaging: contact's normalised number used first for WhatsApp/Signal/Telegram (fallback SIM/network country then locale); Snapchat copies the number before opening the app; fallback to app home shows a message.
- Search: debounce and clean cancellation of stale scans, alias labels cached per version, icons/photos kept in a bounded LRU cache with target size.
- Settings: total offline models size computed off the main thread, scrollbar drawn without recomposing on every pixel, "Data usage" shortcut hidden before Android 9.
- Cleanup: unused resources and annotation removed, URI/normalisation/cancellation tests and an instrumented smoke test added.

## 0.25
- Multi-number contacts: show the Android label of each number (Mobile, Work…) in the list and number chooser.
- "Message" button: offers SMS and installed apps among WhatsApp, Signal, Telegram and Snapchat, opening a chat by number for WhatsApp, Signal and Telegram (Snapchat opens the app).

## 0.24
- Privacy: automatic Android backup disabled (`allowBackup=false`); only manual backup/restore transfers data.
- Stability: ML Kit clients closed (language change, rotation), model preparation no longer interrupted by cancellation, per-language delete, drawing area blocked with a message while loading.
- Permissions: Contacts permission is no longer requested on every launch after denial; lists reload when returning to the app and after granting in system settings.
- Drawing: stale recognition results ignored (no correction applied to the wrong glyph), Space button respects the pending glyph, learning can be reverted.
- Backup/restore: chosen parts preserved while the picker is open, bounded reading off the main thread, model languages and sizes validated/localized.
- Faster search (off main thread, single normalisation) without combinatorial blow-up; scrollable dialogs and UI fixes.

## 0.23
- Fixed model always unavailable in release and the "Download model" link doing nothing: R8 removed ML Kit component constructors (`ComponentRegistrar`), so `RemoteModelManager.getInstance()` returned null. Added a ProGuard rule keeping their constructors; model download from the drawing area now works.

## 0.22
- Model unavailable or deleted: the drawing area shows the message and a "Download model" link that restarts preparation/download.

## 0.21
- Fixed release startup crash: WorkManager (transitive dependency of ML Kit) could no longer find its Room database constructor after R8; added a ProGuard rule to keep `<init>()` on `RoomDatabase` subclasses.

## 0.20
- The divider between results and the drawing area now uses the icon's orange gradient and is 4 dp thick.
- Automatic versioning and PressIA-style release APK generation (R8 + shrunk resources, dated naming, release signature separate from debug).

## 0.19
- Fixed multi-stroke drawing (e.g. "B"): the pause delay no longer runs while a stroke is in progress, so the letter is not recognised mid-drawing.

## 0.18
- Exclusion list: category shown under each item (Contact, App, Setting).
- Settings: language selects (app, handwriting) become bordered dropdown fields with an arrow and a check mark on the selected option.
- Space halved between the recognised query and candidate corrections, which are now compact and clickable.
- Results: letters/digits matching the search are bold (accents, handwriting confusions and aliases included).

## 0.17
- "Exclusion list" placed right below "Alias list" in settings and opened in a dialog on tap (with "Restore").
- Reliable drawing while results update: the current gesture is no longer interrupted and ink shows live under the finger.

## 0.16
- Added spacing between the title and the first result; smaller result icons.
- Choice of items to back up/restore now opens when tapping Back up or Restore (settings, aliases, usage history, learning, exclusions).
- Single widget, resizable from 1×1 to 2×1, using the app icon's orange gradient background.
- Exclude a result from future searches (long-press dialog); exclusions list in settings to restore an item.
- "Alias list" in settings to view, edit or delete aliases.
- Documentation and changelog available in French and English.

## 0.15
- Results list scrolls back to top on every new letter/search and when clearing.
- Home title adapts to enabled categories ("Write to find (contact, app or setting)").
- Settings: help icon next to the gear; scrollbar flush to the right edge; thinner pause and stroke-width sliders; light separators between blocks; alias hint first and separated; Download button hidden when the model is ready; app language setting (model language follows); choose items to back up/restore; confirmation before clearing usage history.
- Contact photos (or initial) and app/settings icons shown in results.

## 0.14
- Settings button replaced with a gear icon.
- First launch: choose pause between letters (short 350 ms, medium 500 ms, long 650 ms) and search categories (all by default), saved and editable in settings.
- Handwriting model language actually in use displayed in settings (e.g. "Model in use: Français (fr-FR)").
- Search categories moved right after pause; visible scrollbar in the settings dialog.
- Handwriting confusions: O also finds 0; i also finds l and 1; S/5, B/8, Z/2, G/Q/6/9.

## 0.13
- Continuous writing: several letters drawn in a row without pausing are recognised as one string (word) and searched as such; learning and backup accept multi-letter candidates.

## 0.12
- Horizontal left-to-right handwriting stroke is no longer treated as "clear all": it is recognised as handwriting (Clear button remains).

## 0.11
- Main screen reorganised: results on top, handwriting area at the bottom.

## 0.10
- Version shown at top right of the Settings dialog, on the title line in smaller type, as v0.x; tapping it opens the changelog.

## 0.9
- Icon applied as mirrored version: magnifier on the right, handwriting to the left (icon and header).

## 0.8
- Icon: single white handwritten stroke forming the magnifier (ring, looped handle and signature) on an orange gradient background.

## 0.7
- Icon: clearer magnifier (closed ring, clean handle) with a finger stroke inside.

## 0.6
- Icon restyled: magnifier and finger stroke in one thin white line on indigo-to-royal-blue gradient; same style in the app header.

## 0.5
- Icon: wavy finger stroke inside the magnifier (replaces letter G), and icon shown at top left of the main screen.

## 0.4
- Adaptive icon: magnifier and finger-drawn letter G on a blue gradient background.

## 0.3
- P1: adjustable stroke width, offline model management (size, delete, re-download).
- Aliases per contact, app or setting (long-press a result).
- Handwriting learning: a corrected candidate is ranked up next time and remembered.
- Bilingual French / English UI (follows the system language).
- 1×1 and 2×1 widgets opening search.
- Full backup / restore: settings, aliases, usage frequencies and handwriting learning.

## 0.2
- Full search: contacts (multiple numbers), installed apps and Android settings shortcuts.
- Candidate-based recognition: all plausible letters of a glyph are tried; ranking by prefix then local usage frequency.
- Gestures: swipe left to delete the last letter, up for a space.
- Actions: direct call (permission asked on first call, fallback to dialer) and SMS; open apps and settings.
- Settings: pause in 10 ms steps (200–1500 ms), light/dark/system theme, handwriting language, toggleable categories, manual backup/restore, clear usage history, assistant role.
- Access: static shortcut, Quick Settings tile, assistant intent.
- Unit tests for search engine, gestures, settings backup and changelog.

## 0.1
- Character recognition engine (ML Kit Digital Ink, models downloaded on device).
- Stroke segmentation with adjustable pause.
- Test screen: finger drawing, candidates and score.
- Light / dark / system theme.
