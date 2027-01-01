# Gesture Search — notes pour les agents

Mémoire d'ingénierie du projet (même rôle que `AGENTS.md` dans PressIA).
Une ligne = un piège ou une règle qui ne se devine pas dans le code.

## Projet

- Application Android `fr.jeancyrilp.gesturesearch` : rechercher contacts, applis et
  raccourcis de réglages en dessinant des lettres au doigt (successeur de Google Gesture
  Search). Tout reste sur l'appareil ; le réseau ne sert qu'au modèle ML Kit.
- `compileSdk` / `targetSdk` 37, `minSdk` 26. AGP 9.5.1 avec **Kotlin intégré** (ne jamais
  appliquer `org.jetbrains.kotlin.android`), plugin Compose 2.4.20, BOM Compose 2026.09.00.
- Fichiers sources : `app/src/main/java/fr/jeancyrilp/gesturesearch/` (racine : `MainActivity`,
  `SearchScreen`, `SettingsDialog`, `OnboardingDialog`, `HelpDialog`, `SettingsStore`,
  `AppLocale` ; `recognition/` : `MlKitCharacterRecognizer`, `GlyphSegmenter`,
  `GestureClassifier`, `ModelManager` ; `search/` : `SearchEngine`, `SearchModels`,
  `Repositories`, stores Alias/Exclusion/Usage/Learning ; `widget/SearchWidgets.kt`).
- Chaque nouveau fichier source porte l'en-tête SPDX (`SPDX-FileCopyrightText` +
  `SPDX-License-Identifier: AGPL-3.0-only`).
- Ne jamais désinstaller/désactiver/effacer les données d'une autre appli sans accord
  explicite. Ne jamais `git push` ni créer de release GitHub sans demande explicite.

## Machine, build et tests

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat :app:compileDebugKotlin --console=plain --offline
.\gradlew.bat :app:testDebugUnitTest --console=plain --offline
.\gradlew.bat :app:assembleDebug       --console=plain --offline
.\gradlew.bat :app:assembleRelease     --console=plain --offline
.\gradlew.bat :app:lintDebug           --console=plain --offline
```

- JDK : `C:\Program Files\Android\Android Studio\jbr` (JDK 25, piloté par Gradle 9.9.1) ;
  le JDK 17 `%LOCALAPPDATA%\Temp\opencode\tools\jdk-17.0.21+9` convient aussi s'il fournit `javac`.
  SDK Android : `%LOCALAPPDATA%\Android\Sdk`.
- Émulateur de test : `Pixel_10` (`emulator-5554`, vérifications manuelles), AVD dédié aux tests
  instrumentés `Pixel_Test` (`emulator-5556`, `-no-window`, headless) : lancer
  `connectedDebugAndroidTest` avec `ANDROID_SERIAL=emulator-5556` après avoir démarré `Pixel_Test`
  sans fenêtre et attendu ~20 s après `sys.boot_completed=1` (sinon crash d'instrumentation transitoire).
  Installer : `:app:installDebug` ou `adb install -r`.
- Tests unitaires JVM : `GlyphSegmenterTest`, `GestureClassifierTest`, `SearchEngineTest`
  (dont `matchedRanges`), `SettingsBackupTest`, `ModelManagerTest`, `ChangelogTest`.
  Tests instrumentés `SmokeTest` (démarrage), `UiFlowsTest` (Compose UI : onboarding, alias/exclusion/reset usage, réglages en préparation/prêt), `SettingsStoreTest` (persistance des modèles supprimés) et `UsageStoreTest` (reset d'usage) via `:app:connectedDebugAndroidTest` ;
  dépendances Espresso/runner épinglées en alpha pour API 37.
  Pas de tests UI Compose de bout en bout (dessin/contacts/SAF/widget) (voir `TESTS.md` / `TESTS.en.md`).
- Lint : pas de `disable` propre à PressIA ici ; le projet passe `lintDebug` sans erreur.
  Les dialogues Compose ont leur propre contexte : utiliser `LocalizedAlertDialog`, pas
  `AlertDialog`, sinon les libellés restent dans la langue du système au lieu de la langue
  de l'application choisie.

## Version automatique et release

- **`version.properties`** porte `versionCode`, `versionName`, `sourceHash`. Le script
  `app/build.gradle.kts` calcule l'empreinte SHA-256 de `app/src/main/**` + ce script ; si
  elle change, la mineure passe de `0.x` à `0.(x+1)` et `versionCode` +1, une fois par
  évolution (même principe que PressIA). L'empreinte est réécrite à chaque build. Tant que
  l'incrément n'est pas commité, la version est conservée. Ne pas éditer les numéros à la
  main ; commiter `version.properties` avec l'évolution. Les tests et la documentation ne
  sont pas dans l'empreinte.
- **Nommage des APK** (tâches `renameDebugApk` / `renameReleaseApk`, copie sans déplacement,
  `onlyIf` sur l'échec de l'assemblage) :
  `app/build/outputs/apk/{debug,release}/GestureSearch-<version>-{debug,release}-<date>.apk`.
- **Release** : `isMinifyEnabled = true`, `isShrinkResources = true`, règles
  `proguard-rules.pro` (`-keepnames class fr.jeancyrilp.gesturesearch.**`), exclusion
  `META-INF/{AL2.0,LGPL2.1}`.
- **Signature distincte** : la release utilise `gesturesearch-release.keystore` (alias
  `gesturesearch`) et `keystore.properties`, tous deux ignorés par git ; le debug garde la
  clé debug Android par défaut. Ne jamais signer la release avec la clé debug comme le fait
  PressIA. `packageRelease` échoue explicitement si `keystore.properties` manque. Sauvegarder
  le keystore et son mot de passe : sans eux, impossible de mettre à jour une release
  installée.
- **Taille de la release (~30–32 Mo)** : `libdigitalink.so` de ML Kit pèse ~27,8 Mo pour
  les 4 ABIs (x86 8,6 / x86_64 8,4 / arm64 6,6 / armeabi-v7a 4,3 Mo) ; le reste est
  `classes.dex` (~1,7 Mo compressé), ressources/icônes. Réduire la taille exige des ABI
  splits ou un `.aab` (APK par architecture ≈ 10–11 Mo), pas R8. Ne pas retirer d'ABI sans
  accord (émulateur x86_64 et vieux appareils 32 bits).
- **Publication GitHub** : dépôt public `https://github.com/JC-LGMS/GestureSearch` (branche
  `main`). Chaque push qui livre du code s'accompagne d'une release GitHub
  `v<versionName>` avec l'APK release en asset et des notes en français (`gh release create
  v0.21 app/build/outputs/apk/release/GestureSearch-0.21-release-<date>.apk --title
  "Gesture Search 0.21" --notes-file <notes>`). L'APK est signé avec la clé release dédiée
  (le dire dans les notes) ; ne jamais publier `gesturesearch-release.keystore` ni
  `keystore.properties`. Ne jamais `git push` ni créer de release sans demande explicite.
- Après un changement de `proguard-rules.pro` ou de configuration release, tester la release
  sur appareil (R8 peut casser ce que le debug ne voit pas).
- **Piège R8 vécu (0.22 → 0.23)** : ML Kit découvre ses composants par réflexion via les
  métadonnées de manifeste (`ComponentRegistrar`) ; R8 retirait leurs constructeurs, donc
  `MlKitContext.get(RemoteModelManager.class)` renvoyait `null` et `prepare()` levait une
  `NullPointerException` (`getClass()` sur null) immédiate en release uniquement (le clic
  « Télécharger le modèle » semblait sans effet). `proguard-rules.pro` garde `<init>()` de
  toute classe implémentant `com.google.firebase.components.ComponentRegistrar` ; vérifier
  en release sur appareil que `prepare()` aboutit (le modèle se télécharge).
- **Piège R8 vécu (0.20 → 0.21)** : ML Kit tire `androidx.work:work-runtime:2.7.0` +
  `room-runtime:2.2.5` ; R8 supprimait le constructeur sans argument de
  `androidx.work.impl.WorkDatabase_Impl`, d'où un crash au démarrage de la release
  (`InitializationProvider` → `WorkManagerInitializer` → « Failed to create an instance of
  androidx.work.impl.WorkDatabase »). `proguard-rules.pro` garde `<init>()` de toute classe
  étendant `androidx.room.RoomDatabase` ; vérifier la présence du constructeur dans le dex
  release (`dexdump`) et démarrer la release sur un AVD dédié.

## Dessin et reconnaissance

- Le canevas de dessin est en bas ; les résultats en haut, séparés par un bandeau orange
  dégradé de 4 dp (`#FFA94A` → `#E2530A`, couleurs du fond d'icône).
- Le `Canvas` utilise `pointerInput(drawingReady)` (dessin seulement quand le modèle est prêt) + `rememberUpdatedState` et conserve les points du
  trait courant dans `activePoints` (`SnapshotStateList`) : une recomposition (résultats
  qui arrivent pendant le tracé) ne doit jamais annuler le geste en cours. Ne pas remettre
  de clés dépendant de l'état dans `pointerInput` hors `drawingReady`.
- Le délai de pause est annulé dès le `DOWN` (`onStrokeStart`) et ne repart qu'au
  relâchement (`onStroke`) : sinon un « B » en plusieurs traits se fait reconnaître au milieu
  du tracé. `GlyphSegmenter.maxGapMs` suit le réglage (pas de 10 ms, 200–1500 ms).
- Gestes : glisser vers la gauche = effacer la dernière lettre ; vers le haut = espace. Un
  trait horizontal gauche → droite reste une écriture (ne pas le transformer en « tout
  effacer », le bouton Effacer sert à ça). Un appel ou le choix d'un fournisseur de message
  passe par `openNumber`/`openMessaging`, qui appellent `resetSearch()` pour vider la requête.
  Un appui sur la ligne/nom d'un contact passe par `openContactCard()` (ACTION_VIEW sur
  `contactUri`) sans vider la recherche ; les boutons Appeler/Message gardent `openContact()`.
  Appui long : `AliasEditDialog` propose aussi `onResetUsage` (`UsageStore.reset(id)`, seulement
  si le compteur est > 0) qui remet la fréquence d'ouverture à zéro sans toucher au reste.
- Plusieurs lettres sans pause forment un seul `QueryGlyph` : les candidats ML Kit sont des
  `String` (une ou plusieurs lettres), normalisés sans accent/ponctuation. `SearchEngine`
  matche aussi les confusions O↔0, i↔l↔1, S↔5, B↔8, Z↔2, G↔Q↔6↔9 et calcule
  `matchedRanges` pour la mise en gras des résultats (accents/ponctuation compris).
  `SearchItem.normalizedLabel` est précalculé à la création ; `SearchScreen` mémoïse des
  instantanés alias/usage/exclusions par version (alias normalisés une fois) pour éviter les
  lectures SharedPreferences par élément et par requête.
- Modèle ML Kit téléchargé à la demande (`RemoteModelManager`) ; taille du dossier mesurée
  dans `files/mlkit_digital_ink_recognition` ; bouton Télécharger affiché seulement si le
  modèle n'est pas prêt, Supprimer sinon. Modèle `Preparing` : zone de dessin bloquée avec
  message et bouton Télécharger masqué dans les réglages. Modèle `Failed` ou `Deleted` : la
  zone de dessin affiche le message et un lien souligné « Télécharger le modèle » qui appelle
  `downloadModel()`. Fermer les `DigitalInkRecognizer` (`DisposableEffect`) ; `prepare()`
  ferme l'ancien client. Suppression suivie par langue et persistée dans `SettingsStore`
  (`deletedModelLanguages`/`setModelDeleted`, clé `deleted_models`) : pas de retéléchargement
  automatique au redémarrage, effacée seulement par le bouton Télécharger.
- Apprentissage : `LearningStore` mémorise les corrections `top>choisi` (chaînes possibles
  de plusieurs lettres) ; les candidats corrigés remontent à score égal, `QueryGlyph.originalTop`
  garde le meilleur candidat ML Kit d'origine et rechoisir ce candidat efface la correction.
- Contacts : chaque numéro porte le libellé Android (`Phone.getTypeLabel`) ; les applis de messagerie
  sont détectées par paquet (déclarer chaque `<package>` dans `<queries>` du manifeste) et
  ouvertes par deep link avec le numéro normalisé du contact en priorité (sinon E.164 via pays
  SIM/réseau puis locale) (`wa.me`, `sgnl://signal.me`, `tg://resolve`). Snapchat n'a pas de
  lien par numéro : le numéro est copié dans le presse-papiers avant d'ouvrir l'appli, et un
  repli sur l'accueil affiche un toast. La liste des numéros est affichée avec libellé dès
  qu'un contact en a plusieurs ou dans le choix du numéro.
- Permissions contacts : demande automatique au plus une fois (`contacts_permission_asked`),
  à nouveau sur activation explicite du switch. Contacts rechargés via `ContentObserver` et
  changement de permission au retour ; applis/messagerie via broadcast `PACKAGE_*` (pas de
  relecture complète à chaque `ON_RESUME`). Reconnaissances suivies par id de glyphe et
  annulées/ignorées si le glyphe a disparu. Curseurs pause/épaisseur : brouillon local commité
  au relâchement (`onValueChangeFinished`), `allItems` mémoïsé ; photos contact sous-échantillonnées.

## Réglages, sauvegarde et langues

- Réglages : « Liste des alias » puis « Liste des exclusions » en tête (chacune ouvre une
  fenêtre au clic ; les exclusions affichent leur catégorie), pause, catégories, épaisseur
  du trait, thème, langue de l'application, langue d'écriture + modèle utilisé, modèle hors
  ligne, sauvegarde/restauration, historique, assistant. Séparateurs légers entre blocs,
  ascenseur collé au bord droit, sélecteurs de langue en champs déroulants encadrés.
- Premier lancement obligatoire (`OnboardingDialog`, marqueur `onboarding_done`) : pause
  350/500/650 ms et catégories (toutes par défaut).
- La sauvegarde/restauration demande au clic quels éléments choisir (réglages, alias,
  historique d'usage, apprentissage, exclusions). Format texte `clé=valeur` avec en-tête
  `# parts=...` ; conserver la lecture des anciennes sauvegardes sans en-tête
  (`SettingsBackupTest`). La restauration n'applique que l'intersection fichier × choix.
  `allowBackup=false` + `dataExtractionRules` (exclusion totale `<cloud-backup>`, `<device-transfer>`
  inclut tout pour autoriser le transfert appareil-à-appareil) + `backup_rules.xml` (`fullBackupContent`) ; lecture bornée
  (`readBackupText`, 1 M caractères) hors thread principal, parties choisies en
  `rememberSaveable`, `language_tag` validé contre `WRITING_LANGUAGE_TAGS`. Langues d'écriture :
  liste unique `WRITING_LANGUAGE_OPTIONS` (tag -> libellé) dans `SettingsStore`, réutilisée par
  les réglages et testée (`SettingsBackupTest`).
- « Effacer l'historique d'usage » demande une confirmation.
- Langue de l'application (`""`/`fr`/`en`) : `ProvideAppLocale` crée un `ContextWrapper` avec
  la locale choisie ; tous les `AlertDialog` doivent passer par `LocalizedAlertDialog`
  (les dialogues n'héritent pas des `CompositionLocal`). `effectiveModelLanguageTag` :
  langue d'écriture explicite, sinon langue de l'application (`fr-FR`/`en-US`), sinon
  système avec repli `en-US`. Changer la langue déclenche la préparation/téléchargement du
  modèle correspondant.
- Le changelog affiché est `assets/changelog.md` ou `changelog-en.md` selon la langue
  (même chose pour les docs racine `FEATURES(.en).md`, `TESTS(.en).md`, `strings.xml` /
  `values-en/strings.xml`). Toute évolution visible doit être reportée dans les deux
  langues et dans le changelog avant le build final (la version vient de
  `version.properties`).

## Icône, widget et accès

- Icône adaptative vectorielle (`drawable/ic_launcher_foreground.xml` en version miroir :
  loupe à droite, écriture à gauche ; `ic_launcher_background.xml` orange `#FFA94A` →
  `#E2530A`) ; la pastille d'en-tête réutilise le foreground à 1,5×. Ne pas régénérer par
  image IA sans crédits disponibles.
- Icônes vectorielles : actions `ic_call`/`ic_message`, fournisseurs `ic_provider_*`
  (WhatsApp, Signal, Telegram, Snapchat), teintées par `Icon` ; ne pas utiliser d'images IA.
  Les boutons fournisseurs (SMS + applis) sont dans un `FlowRow` pour que tous restent visibles
  (Telegram/Snapchat ne doivent pas sortir de l'écran).
- Widget unique `SearchWidgetProvider` (`res/xml/widget_search_info.xml`), redimensionnable
  horizontalement 1×1 → 2×1, fond `widget_background.xml` = même dégradé orange que
  l'icône. Ne pas recréer deux providers identiques.
- Tuile Réglages rapides `SearchTileService`, raccourci statique `res/xml/shortcuts.xml`,
  rôle assistant (`ROLE_ASSISTANT`, Android 10+) : ouvre l'appli en plein écran, pas
  d'overlay.

## Limites connues / à ne pas « corriger » sans demande

- Tests instrumentés `SmokeTest` + `UiFlowsTest` + `SettingsStoreTest` + `UsageStoreTest` sur `Pixel_Test` headless (`emulator-5556`, `connectedDebugAndroidTest`) ; vérifications manuelles sur `Pixel_10` (captures + adb) ; pas de tests de bout en bout du dessin/contacts/SAF/widget.
- `P2` (voir `FEATURES.md`) : IME manuscrit, lanceur/assistant en surimpression, défilement
  au doigt pendant le dessin, exclusion avancée par profils, annonces TalkBack.
- Release R8 : testée sur AVD `Pixel_Test` (versions 0.23–0.24), pas d'installation sur appareil
  physique (signature release distincte de la debug) ; sauvegarder `gesturesearch-release.keystore`
  et `keystore.properties`.
