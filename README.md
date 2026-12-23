# Gesture Search

[English version](#english)

Rechercher un contact, une appli ou un réglage Android en dessinant des lettres au doigt,
sans clavier. Tout reste sur l'appareil (reconnaissance ML Kit Digital Ink, historique et
alias locaux) ; le réseau ne sert qu'à télécharger le modèle d'écriture.

Dépôt public : https://github.com/JC-LGMS/GestureSearch — releases : https://github.com/JC-LGMS/GestureSearch/releases

## Documentation

- [AGENTS.md](AGENTS.md) — mémoire d'ingénierie (pile, pièges, version/release, signature).
- [FEATURES.md](FEATURES.md) / [FEATURES.en.md](FEATURES.en.md) — fonctionnalités FR/EN.
- [TESTS.md](TESTS.md) / [TESTS.en.md](TESTS.en.md) — tests techniques et fonctionnels FR/EN.
- Aide intégrée et changelog bilingues dans l'application.

## Build

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Temp\opencode\tools\jdk-17.0.21+9"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat :app:testDebugUnitTest --console=plain --offline
.\gradlew.bat :app:assembleDebug      --console=plain --offline
.\gradlew.bat :app:assembleRelease    --console=plain --offline
```

- APK : `app/build/outputs/apk/{debug,release}/GestureSearch-<version>-{debug,release}-<date>.apk`.
- Version automatique via `version.properties` ; release R8 signée avec
  `gesturesearch-release.keystore` + `keystore.properties` (ignorés par git), distincte de
  la clé debug.
- Android 8.0+ (`minSdk 26`), `compileSdk`/`targetSdk` 37.

## English

Gesture Search finds contacts, apps and Android settings shortcuts by drawing letters with
your finger. Everything stays on device; the network is only used to download the ML Kit
handwriting model. See [FEATURES.en.md](FEATURES.en.md) and [TESTS.en.md](TESTS.en.md);
engineering notes (in French) are in [AGENTS.md](AGENTS.md).
