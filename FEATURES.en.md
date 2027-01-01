# Features — Gesture Search

Find a contact, an app or a setting by drawing letters with your finger, no keyboard.
Everything happens on the device; no account, no ads.

## MVP (P0) — implemented

### Input
- Results on top of the screen (back to top on every new search/clear), 4 dp orange gradient divider, dedicated drawing area at the bottom: draw a letter with your finger; the query appears large with the last glyph's candidates (compact corrections right below). Each result shows the contact photo (or initial), app icon or settings icon, and bolds the letters/digits matching the search (aliases included).
- Home title adapts to enabled categories: "Write to find (contact, app or setting)", or only the checked categories.
- One glyph = one or more strokes; a pause (500 ms by default) separates two glyphs. The pause delay does not run while a stroke is in progress (finger down), so multi-stroke letters such as "B" are not recognised prematurely.
- First launch: guided choice of the pause between letters (short 350 ms / medium 500 ms / long 650 ms) and search categories (all by default), editable later in settings.
- Several letters written in a row without waiting form one glyph: ML Kit recognises the whole as a string ("bonjour") and search filters on that string or its candidates.
- Gestures: swipe left = delete last letter; swipe up = space. A horizontal left-to-right stroke stays handwriting. "Space" and "Clear" buttons as backup (clear-all is the button).
- Pause between letters adjustable in 10 ms steps (200 to 1500 ms, default 500 ms).
- Spacing between the title and first result; result icons displayed smaller (32 dp).

### Recognition (engine)
- ML Kit Digital Ink Recognition, on device (`fr.jeancyrilp.gesturesearch.recognition`).
- Language model downloaded once (~ 20 MB), visible state: preparing (drawing area blocked with a message) / ready / failed. When unavailable or deleted, the drawing area shows the message and a "Download model" link to restart the download.
- Several candidates per glyph with score; all plausible interpretations of a glyph are tried by search.
- Handwriting language chosen in settings (default: system language, fallback `en-US`) among verified ML Kit languages.
- Active model language shown in settings, e.g. "Model in use: Français (fr-FR)".

### Search
- Device contacts (`READ_CONTACTS`), case- and accent-insensitive "contains" search.
- Matching on word prefixes, then anywhere inside a word; multiple words possible (space).
- Handwriting lookalikes: O ↔ 0; i ↔ l ↔ 1; S ↔ 5; B ↔ 8; Z ↔ 2; G ↔ Q ↔ 6 ↔ 9.
- Ranking: name starting with query first, then word start, then presence; ties by opening frequency (learned locally) then alphabetical.
- Installed apps (display label, launch) and common Android settings shortcuts.
- Categories toggleable in settings, listed first right after pause.
- Exclude a result from future searches (button in long-press dialog); "Exclusion list" in settings (below "Alias list") opens a dialog showing each item's category (Contact, App, Setting) so it can be restored.
- Live ink under the finger and gesture protected from recompositions: result updates while drawing no longer break the current letter.

### Actions
- Tap a contact name opens its Android contact card; the "Call" button calls directly a single-number contact (phone permission asked on first call, fallback to dialer if denied).
- Contact with several numbers: the chooser shows the Android label of each number (Mobile, Work…) and lets you call the chosen number.
- "Call" and "Message" buttons on a contact row, with phone and chat-bubble icons; Message offers SMS and, when installed, WhatsApp, Signal, Telegram and Snapchat with their icon (chat by number for WhatsApp, Signal and Telegram; Snapchat opens the app after copying the number, with a message when chat deep link is unavailable).
- After a call or choosing a messaging provider, the drawn query is reset for the next search.
- Tap an app to open it; tap a setting to open the matching Android screen.

### Access
- Static shortcut (long-press the app icon).
- Quick Settings tile (Android 7+).
- Default assistant role (button in settings, Android 10+, when available).
- Help icon next to the gear explaining how the app works.

### Settings & privacy
- Settings: pause, search categories first, stroke width, light / dark / system theme, visual bordered dropdown selects for app language (system/French/English) and handwriting language, active model language, offline model management, visible scrollbar, light separators between blocks; persisted locally and backed up/restored only by the manual backup (automatic cloud backup disabled, device-to-device transfer allowed).
- Settings button is a gear icon at top right; help icon next to it.
- Manual full backup / restore (settings, aliases, usage history, learning, exclusions) to a text file via Android file picker, backward compatible with older backups. Tapping Back up or Restore opens a choice dialog with checkboxes for the items to include/restore.
- "Alias list" and "Exclusion list" at top of settings, each opening its dialog on tap: view, edit or delete aliases; restore excluded items.
- Version displayed in settings; tapping it opens the per-version changelog (French/English).
- App language (system/French/English); when handwriting language is "Same as app", the offline model for that language is downloaded.
- Clearing usage history asks for confirmation. Download button only appears when the offline model is not ready.
- Permissions requested at the right time (contacts when enabling category / first launch once only, denial remembered; phone on first action); lists reload when returning to the app.
- No data sent or stored in the cloud; network only downloads the model and its updates.
- Clear local usage history.

## P1 — implemented

- Handwriting learning: tapping another candidate than the best corrects the glyph and remembers it; the corrected candidate rises in later recognitions; tapping the best ML Kit candidate again clears the correction.
- Adjustable stroke width (2 to 14 dp, 0.5 dp steps), thin sliders for pause and stroke width.
- Offline model management: total offline models size displayed, current model deletion (remembered until explicit download), re-download.
- Aliases per contact, app or setting (long-press a result) and alias list in settings; alias searched like the name. Long-press also offers "Reset usage to zero" for an already used item (aliases/exclusions untouched).
- Bilingual French / English UI (system language or app language setting, `values-en`).
- Single widget resizable from 1×1 to 2×1 horizontally, orange gradient background matching the icon.
- Search exclusions with settings list to restore items.
- Adaptive icon in mirrored style (single white handwritten stroke forming the magnifier: ring, looped handle and signature on the left, orange gradient background, monochrome variant), also shown at top left of the main screen.
- Manual backup/restore includes everything: settings (stroke width and language included), aliases, usage frequencies, handwriting learning and exclusions, reading older backups.
- Automatic versioning (`version.properties`) and R8 + resource-shrunk release, APKs named `GestureSearch-<version>-<variant>-<date>.apk`, release signature separate from debug.
- Documentation (features, tests, in-app help, changelog) available in French and English.

## P2 (later)

- Built-in handwriting keyboard (IME).
- Launcher (home screen mode) or overlay assistant.
- Finger scrolling of the result list while drawing (like Google Gesture Search).
- Advanced contact exclusion (per-level hiding, work/personal profiles) — simple per-result exclusion already exists.
- Sync/export of frequencies and aliases in a local backup.
- Accessibility: result announcements, no-drawing mode for TalkBack.

## Out of scope (assumed)

- Cloud accounts, ads, telemetry, server sync.
- Offline recognition with no model at all (ML Kit models are the chosen piece).
- iPhone / tablet: target Android 8.0+ phone (minSdk 26).
