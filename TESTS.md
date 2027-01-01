# Tests — Gesture Search

## Tests techniques automatisés

### Tests unitaires (JVM, sans appareil)

| Classe | Ce qui est vérifié |
|--------|--------------------|
| `GlyphSegmenterTest` | Regroupement des traits rapprochés, fermeture du glyphe après une pause, borne exacte de la pause, vidage par `take()`. |
| `GestureClassifierTest` | Glissements gauche (effacer) et haut (espace) ; glissement droite et tracé horizontal gauche → droite laissés en lettre ; glissement bas, trait court, courbe ou lent laissé en lettre. |
| `SearchEngineTest` | Normalisation casse/accents/ponctuation, libellé normalisé précalculé à la création, interprétations multiples d'un glyphe, préfixe > début de mot > présence, fréquence puis alphabétique, mots séparés par espace, requête vide, glyphe inconnu, limite de résultats, extraction des candidats ML Kit (lettres et groupes de lettres), affichage du libellé des numéros de contact, construction des URI de messagerie et priorité au numéro normalisé, recherche annulée qui s'arrête tôt, plusieurs lettres sans pause reconnues comme une chaîne, recherche par alias (brut ou déjà normalisé), apprentissage qui remonte le candidat corrigé (lettre ou mot) en conservant le meilleur candidat ML Kit d'origine, requête longue ambiguë sans explosion combinatoire, confusions manuscrites O↔0, I↔L↔1, S↔5, B↔8, Z↔2, G↔Q↔6↔9, plages de mise en gras (accents, confusions, groupes de lettres, ponctuation). |
| `SettingsBackupTest` | Pas de 10 ms et bornes 200-1500 ms, pas de 0,5 dp pour l'épaisseur, cohérence/unicité des langues d'écriture, aller-retour complet, sauvegarde/restauration partielles par éléments (réglages, alias, usage, apprentissage, exclusions), compatibilité ancienne sauvegarde, tolérance espaces/commentaires, lecture bornée du fichier, rejet d'un fichier incomplet, hors plage, booléen, thème, langue d'écriture non supportée, langue d'application, partie, entrée d'usage/apprentissage/exclusion invalide. |
| `ModelManagerTest` | Formatage lisible des tailles de modèle selon la locale et les unités (Mo/Ko/o, MB/KB/B). |
| `ChangelogTest` | Lecture des versions `## x.y` et de leurs lignes `- ...`, ignore le texte hors version. |

### Tests instrumentés

`SmokeTest` lance `MainActivity` avec `ActivityScenario` et vérifie qu'elle ne se termine pas immédiatement. `UiFlowsTest` (Compose UI) vérifie l'onboarding par défaut, l'enregistrement, l'exclusion et la remise à zéro d'utilisation depuis le dialogue d'alias, l'état « préparation du modèle » et l'état prêt (taille totale + bouton Supprimer) des réglages. `SettingsStoreTest` vérifie la persistance de la suppression d'un modèle entre deux instances de `SettingsStore`. `UsageStoreTest` vérifie la remise à zéro d'un compteur d'usage.

Commande : `.\gradlew.bat :app:connectedDebugAndroidTest --console=plain` (appareil ou émulateur connecté ; sur cette machine, utiliser `Pixel_Test` sans fenêtre sur le port 5556 avec `ANDROID_SERIAL=emulator-5556`). Les versions Espresso/runner de test sont épinglées en alpha récentes pour rester compatibles avec l'API 37 (Espresso 3.5 échoue sur `InputManager.getInstance`).

Commande :

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

Rapport HTML : `app\build\reports\tests\testDebugUnitTest\index.html`.

### Vérifications de build

| Test | Commande / critère |
|------|--------------------|
| Build debug | `.\gradlew.bat :app:assembleDebug --console=plain` → `BUILD SUCCESSFUL`, APK `app\build\outputs\apk\debug\app-debug.apk` et copie datée `GestureSearch-<version>-debug-<date>.apk`. |
| Build release (R8) | `.\gradlew.bat :app:assembleRelease --console=plain` → R8 + réduction des ressources, APK `app\build\outputs\apk\release\GestureSearch-<version>-release-<date>.apk` ; vérifier sur appareil que le manifeste garde le service de tuile, les raccourcis et l'unique widget, et que l'appli démarre sans crash WorkDatabase_Impl (constructeur `<init>()` conservé dans le dex release). |
| Signatures | `apksigner verify --print-certs` : debug signé `CN=Android Debug` (clé debug locale), release signé avec la clé release `CN=Jean-Cyril Poiraud, OU=Gesture Search` (`gesturesearch-release.keystore` + `keystore.properties`, ignorés par git) ; empreintes différentes. Sans `keystore.properties`, `packageRelease` échoue explicitement. |
| Version automatique | `version.properties` (`versionCode`, `versionName`, `sourceHash`) : l'empreinte de `app/src/main` + `app/build.gradle.kts` change → version mineure + `versionCode` incrémentés une fois par évolution (comme PressIA), conservés tant que l'incrément n'est pas commité ; fichier à commiter avec l'évolution. |
| Lint | `.\gradlew.bat :app:lintDebug --console=plain` → aucune erreur bloquante. |
| Manifeste | Permissions `READ_CONTACTS` et `CALL_PHONE` uniquement ; requêtes `LAUNCHER`/`tel`/`smsto` et paquets de messagerie ; `allowBackup=false` + `dataExtractionRules` (cloud exclu, transfert appareil-à-appareil autorisé) + `fullBackupContent` (`backup_rules.xml` excluant tout) ; activité assistant, service tuile, raccourci statique. |
| Compatibilité | minSdk 26, targetSdk 37, aucun usage d'API hors niveau sans garde (`RoleManager` API 29+, `ACTION_DATA_USAGE_SETTINGS` API 28+, tuile PendingIntent API 34+). |

### Tests techniques sur appareil / émulateur

- Installation propre (`adb install -r app\build\outputs\apk\debug\app-debug.apk`), premier lancement réseau actif puis coupé : le modèle reste utilisable hors ligne.
- Mode avion au premier lancement : l'état « Modèle indisponible » s'affiche, pas de crash.
- Rotation / mort du processus : redémarrage sans crash, réglages persistants.
- `adb logcat` : pas d'exception non gérée pendant le dessin, les réglages, les actions et la sauvegarde/restauration.
- Coût mémoire après 30 lettres dessinées d'affilée : pas de fuite visible (Profiler).
- `adb shell dumpsys shortcut` / `cmd shortcut` : raccourci statique présent ; tuile visible dans les Réglages rapides.

## Tests fonctionnels manuels

### Moteur et saisie

| ID | Étapes | Attendu |
|----|--------|---------|
| F-00 | Ouvrir l'application. | La liste des résultats occupe le haut de l'écran ; la zone d'écriture manuscrite est en bas, séparée par un filet. |
| F-00b | Faire défiler la liste, puis ajouter une lettre ou effacer. | La liste revient en haut. Le titre indique « Écrire pour trouver (contact, appli ou réglage) » et s'adapte si une catégorie est décochée. |
| F-00c | Observer les lignes de résultats. | Un contact affiche sa photo (ou son initiale), une appli son icône, un réglage une icône d'engrenage. |
| F-01 | Lancer l'appli, réseau actif, attendre. | « Préparation du modèle… » puis « Dessinez un nom, une appli ou un réglage ». |
| F-02 | Dessiner un « A » au doigt. | La lettre s'affiche dans la requête, des candidats avec score apparaissent, les résultats se filtrent. |
| F-03 | Dessiner un « i » en deux traits (bâton puis point) rapidement. | Un seul glyphe reconnu « i ». |
| F-04 | Dessiner plusieurs lettres d'affilée sans pause (ex. « bonjour »), puis s'arrêter. | L'ensemble est reconnu comme une chaîne (candidats multi-lettres), affiché dans la requête et la recherche filtre sur ce texte. |
| F-04b | Dessiner une lettre, attendre moins que la pause, en dessiner une autre. | Les deux sont reconnues ensemble comme un seul glyphe ; avec une pause supérieure au réglage, elles restent deux glyphes séparés. |
| F-05 | Glisser vers la gauche dans la zone de dessin. | La dernière lettre est effacée. |
| F-06 | Tracer un trait horizontal de gauche à droite dans la zone de dessin. | Le trait est pris en compte comme écriture manuscrite (pas d'effacement de la requête). Tout effacer se fait avec le bouton « Effacer ». |
| F-07 | Glisser vers le haut dans la zone de dessin ou appuyer sur « Espace ». | Un espace est ajouté (pas deux d'affilée). |
| F-08 | Appuyer sur « Effacer ». | Requête, candidats et traits en attente sont vidés. |
| F-09 | Taper sur « Réglages » ou un bouton au-dessus du canevas. | Aucun trait parasite n'est dessiné sous le bouton. |

### Pause réglable (pas de 10 ms)

| ID | Étapes | Attendu |
|----|--------|---------|
| F-09 | Premier lancement (ou après réinitialisation des réglages). | Un dialogue d'accueil demande la pause (Courte 350 ms / Moyenne 500 ms / Longue 650 ms) et les catégories (toutes cochées par défaut) et précise que les choix restent modifiables dans les réglages. |
| F-09b | Choisir « Longue », décocher « Applications », valider. | Pause enregistrée à 650 ms, catégorie Applications désactivée (aucune appli dans les résultats), dialogue non redemandé au lancement suivant. |
| F-10 | Ouvrir Réglages (icône engrenage en haut à droite), déplacer le curseur. | La valeur affichée change par multiple de 10 ms, entre 200 et 1500 ms. |
| F-11 | Régler 300 ms puis fermer, dessiner deux lettres espacées de ~400 ms. | Les glyphes sont séparés dès ~300 ms. |
| F-12 | Régler 1500 ms puis dessiner deux lettres espacées de ~900 ms sans relâcher longtemps. | Elles sont regroupées dans un même glyphe. |
| F-13 | Fermer et relancer l'appli. | La pause réglée est conservée. |

### Thème et langue

| ID | Étapes | Attendu |
|----|--------|---------|
| F-20 | Choisir « Sombre ». | Toute l'interface passe en sombre immédiatement (y compris dialogue, barres système et canevas). |
| F-21 | Choisir « Clair ». | Interface claire immédiate. |
| F-22 | Choisir « Système » et basculer le thème système dans Android. | L'appli suit le système. |
| F-23 | Relancer l'appli. | Le thème choisi est conservé. |
| F-24 | Choisir une autre langue d'écriture (ex. English US). | Nouveau modèle préparé, requête en cours vidée, reconnaissance dans la nouvelle langue. |
| F-25 | Revenir à « Système ». | Modèle de la langue du système utilisé. |
| F-25b | Observer la section « Langue d'écriture ». | La ligne « Modèle utilisé : … (tag) » affiche la langue réellement employée par le modèle (ex. Français (fr-FR)), même quand « Système » est sélectionné. |
| F-25c | Ouvrir les réglages. | « Catégories recherchées » se trouve juste après « Pause entre deux lettres » ; un ascenseur visuel est visible sur le bord droit et suit le défilement. |

### Recherche et classement

| ID | Étapes | Attendu |
|----|--------|---------|
| F-26 | Dessiner « ma » avec un contact « Marc » et une appli « Maps ». | Les deux apparaissent, préfixe avant simple présence. |
| F-27 | Dessiner un « É » ou chercher « Elise » pour un contact « Élise ». | Le contact est trouvé malgré l'accent. |
| F-28 | Ouvrir plusieurs fois un résultat puis refaire la recherche. | Il remonte avant les autres de même priorité. |
| F-29 | Dessiner des lettres ambiguës (ex. glyphe reconnu « A/H »). | Les résultats correspondant à toutes les lettres plausibles sont proposés. |
| F-29b | Dessiner « o » puis chercher, et « i » puis chercher. | « o » trouve aussi les noms/numéros contenant 0 ; « i » trouve aussi ceux contenant l ou 1. De même S↔5, B↔8, Z↔2, G↔Q↔6↔9 (tests unitaires `SearchEngineTest`). |
| F-30 | Désactiver « Applications » puis chercher une appli. | L'appli n'apparaît plus ; réactiver la catégorie la fait revenir. |

### Actions

| ID | Étapes | Attendu |
|----|--------|---------|
| F-31 | Refuser/ne pas avoir la permission téléphone, appuyer sur « Appeler » pour un contact à un seul numéro. | Demande de permission ; si refusée, le clavier téléphonique s'ouvre avec le numéro ; la requête dessinée est effacée. |
| F-32 | Appuyer sur le nom d'un contact. | La fiche Android du contact s'ouvre ; retour à la recherche sans perte de la requête. |
| F-32b | Permission téléphone accordée, appuyer sur « Appeler » pour un contact à un seul numéro. | L'appel démarre directement et la requête dessinée est effacée. |
| F-33 | Appuyer sur « Appeler » pour un contact à plusieurs numéros. | Choix du numéro avec libellé Android (Mobile, Travail…), puis appel ; le bouton Message liste chaque numéro avec libellé et propose SMS et toutes les applis installées (retour à la ligne, Telegram/Snapchat visibles) ; après l'action, la requête est effacée. |
| F-33b | Chercher avec le bouton d'en-tête. | C'est une icône d'engrenage (sans texte visible) qui ouvre les réglages ; à côté, une icône d'aide ouvre un écran expliquant le fonctionnement. |
| F-34 | Appuyer sur « Message » sur une ligne contact avec numéro unique. | L'appli de messagerie s'ouvre vers le numéro (ou choix SMS/WhatsApp/Signal/Telegram/Snapchat si des applis sont installées ; Snapchat copie le numéro et un toast signale l'ouverture sans conversation) ; la requête est effacée après le choix. |
| F-35 | Appuyer sur une appli dans la liste. | L'appli s'ouvre. |
| F-36 | Appuyer sur « Wi-Fi » ou « Affichage » dans les réglages. | L'écran Android correspondant s'ouvre. |
| F-37 | Refuser la permission contacts au premier lancement. | Aucun contact affiché, applis et réglages fonctionnent, pas de crash. |

### Sauvegarde / restauration manuelle

| ID | Étapes | Attendu |
|----|--------|---------|
| F-40 | Régler pause 450 ms, thème Sombre, épaisseur 8 dp, catégories, ajouter un alias, appuyer sur « Sauvegarder », choisir un emplacement. | Toast « Réglages sauvegardés », fichier `gesture-search-settings.txt` créé avec `pause_ms=450`, `theme_mode=Dark`, `language_tag=...`, `contacts_enabled=...`, `apps_enabled=...`, `settings_enabled=...`, `stroke_width_dp=8.0`, `alias:...`, `usage:...`, `learn:...`. |
| F-41 | Changer pause, thème, langue, épaisseur, catégories, alias, appuyer sur « Restaurer », choisir le fichier F-40. | Toast « Réglages restaurés », tous les réglages et données reviennent (y compris alias, usage et apprentissage), conservés après relance. |
| F-42 | Restaurer un fichier texte quelconque ou tronqué. | Toast « Fichier de réglages invalide », réglages inchangés, pas de crash. |
| F-43 | Restaurer une ancienne sauvegarde ne contenant que `pause_ms` et `theme_mode`. | Acceptée, nouveaux champs aux valeurs par défaut. |
| F-44 | Annuler le sélecteur de fichier (sauvegarde ou restauration). | Aucun changement, aucun toast d'erreur. |
| F-45 | Restaurer une sauvegarde avec `pause_ms=200` et `pause_ms=1500`. | Bornes acceptées exactement ; `199` ou `1501` sont refusés (invalide). |
| F-46 | Appuyer sur « Effacer l'historique d'usage ». | Une confirmation est demandée ; « Annuler » ne change rien, « Effacer » vide l'historique (toast « Historique effacé ») et le classement revient à l'ordre alphabétique. |
| F-47 | Dans « Sauvegarde et restauration », décocher Réglages et Apprentissage, sauvegarder puis restaurer après modification. | Seuls les alias et l'historique d'usage sont écrits / restaurés ; les réglages et l'apprentissage ne bougent pas. Un fichier sans les éléments cochés affiche « Aucun élément sélectionné n'est présent dans ce fichier ». |

### Version, changelog et accès

| ID | Étapes | Attendu |
|----|--------|---------|
| F-50 | Ouvrir Réglages. | La version actuelle (par exemple « v0.35 ») est affichée en haut à droite, sur la ligne du titre « Réglages », dans une taille plus petite. |
| F-51 | Appuyer sur la version. | Le changelog s'ouvre et liste toutes les versions depuis la version actuelle jusqu'à 0.1 avec leurs changements (en français ou en anglais selon la langue de l'application). |
| F-80 | Ouvrir l'application. | Le séparateur entre les résultats et la zone de dessin est un bandeau orange dégradé de 4 dp (couleurs du fond de l'icône). |
| F-52 | Fermer le changelog puis les réglages. | Retour à l'écran de recherche sans perte de la requête en cours. |
| F-53 | Appui long sur l'icône de l'appli. | Raccourci « Rechercher » visible et fonctionnel. |
| F-54 | Ajouter la tuile « Recherche au doigt » aux Réglages rapides et appuyer dessus. | L'appli s'ouvre sur l'écran de recherche. |
| F-55 | Dans Réglages, appuyer sur « Définir comme assistant » (Android 10+). | Dialogue système de rôle assistant ; si accepté, le bouton disparaît. |

### P1

| ID | Étapes | Attendu |
|----|--------|---------|
| F-60 | Régler l'épaisseur du trait à 10 dp puis dessiner. | Le trait affiché est plus épais, la valeur persiste après relance. |
| F-61 | Ouvrir Réglages sur la section « Modèle hors ligne » quand le modèle est prêt. | La taille est affichée et seul « Supprimer le modèle » est proposé (pas de bouton Télécharger). |
| F-62 | Appuyer sur « Supprimer le modèle », puis relancer l'appli. | La taille baisse (fichiers du modèle supprimés), l'écran principal indique « Modèle supprimé » et ne reconnaît plus ; après relance l'état supprimé reste affiché sans téléchargement automatique ; la section propose « Télécharger ». |
| F-63 | Appuyer sur « Télécharger » après suppression, réseau actif. | « Préparation du modèle… » puis le titre d'accueil, reconnaissance à nouveau fonctionnelle. |
| F-63d | Modèle supprimé ou indisponible (premier lancement hors ligne), observer la zone de dessin. | Message « Le modèle d'écriture a été supprimé / est indisponible » et lien souligné « Télécharger le modèle » ; le bouton Espace/Effacer sont masqués. Un appui sur le lien relance la préparation/téléchargement et la reconnaissance redevient disponible. |
| F-63b | Dans les réglages, choisir « Langue de l'application » : English, puis Français. | Toute l'interface change de langue immédiatement ; avec la langue d'écriture « Même que l'application », le modèle de cette langue est préparé/téléchargé et « Modèle utilisé » l'indique. |
| F-63c | Ouvrir les réglages. | « Liste des alias » et « Liste des exclusions » sont en premier et séparées ; des séparateurs légers séparent les blocs ; l'ascenseur est collé au bord droit de la popup ; les sélecteurs pause/épaisseur sont fins et fonctionnels. |
| F-64 | Dessiner une lettre, appuyer sur un autre candidat que le premier. | La requête utilise la lettre choisie ; après une nouvelle reconnaissance similaire, ce candidat remonte avant l'ancien meilleur. |
| F-65 | Appui long sur un résultat (contact, appli ou réglage), saisir un alias, enregistrer. | L'alias s'affiche sous le nom, la recherche par l'alias trouve l'élément, il persiste après relance. |
| F-66 | Appui long sur un résultat avec alias, appuyer sur « Supprimer l'alias ». | L'alias disparaît, la recherche par l'alias ne trouve plus l'élément. |
| F-67 | Passer la langue du système en anglais. | Toute l'interface (écran principal, réglages, dialogues) s'affiche en anglais. |
| F-68 | Choisir le widget « Rechercher » dans la liste des widgets, l'ajouter puis le redimensionner de 1×1 à 2×1 horizontalement, appuyer dessus. | Un seul widget est proposé, son fond est le dégradé orange de l'icône, et l'appui ouvre la recherche. |
| F-69 | Sauvegarder avec réglages, alias, usage, apprentissage et exclusions, tout modifier, restaurer. | Tout revient : réglages (dont épaisseur et langue), alias, classement par fréquence, candidat appris, exclusions. |
| F-70 | Ouvrir « Liste des alias » dans les réglages, modifier un alias puis en supprimer un. | La liste montre tous les alias définis avec leur élément ; « Modifier » enregistre le nouveau texte, « Supprimer » retire l'alias, la recherche suit. |
| F-71 | Appui long sur un résultat, « Exclure des recherches ». Puis Réglages, cliquer sur « Liste des exclusions » (placée sous « Liste des alias »), « Réintégrer ». | La fenêtre des exclusions s'ouvre au clic ; le résultat y figure et revient dans les recherches après « Réintégrer ». |
| F-71b | Ouvrir plusieurs fois un résultat, puis appui long et « Remettre l'utilisation à 0 ». | Le compteur d'ouverture de cet élément est effacé (le classement par fréquence repart à zéro) ; alias, exclusion et apprentissage inchangés ; le bouton n'apparaît pas si l'élément n'a jamais été ouvert. |
| F-74 | Dessiner une lettre pendant qu'une reconnaissance précédente met à jour les résultats. | Le trait reste visible sous le doigt et la lettre complète est reconnue (le geste n'est plus interrompu). |
| F-75 | Ouvrir « Liste des exclusions » avec un contact, une appli et un réglage exclus. | Chaque ligne indique la catégorie sous le libellé : Contact, Application ou Réglage. |
| F-76 | Ouvrir les réglages, regarder les champs « Langue de l'application » et « Langue d'écriture ». | Ce sont des champs encadrés avec libellé, valeur et flèche ; le menu ouvert coche l'option sélectionnée. |
| F-77 | Dessiner une lettre, regarder l'espace entre la requête et les corrections candidates. | L'espace est réduit de moitié, les candidats sont compacts et cliquables. |
| F-78 | Chercher « o » ou « i » puis regarder les résultats. | Les lettres/chiffres correspondants sont en gras, y compris 0 pour o, l/1 pour i, les accents et les alias. |
| F-79 | Dessiner la barre d'un « B », relâcher, poser le doigt pour le premier ventre et le garder posé plus longtemps que la pause avant de bouger. | La recherche ne se déclenche pas pendant que le doigt est posé ; elle attend le relâchement et reconnaît les deux traits ensemble. |
| F-72 | Appuyer sur « Sauvegarder » puis sur « Restaurer ». | Une fenêtre demande à chaque fois quels éléments choisir (réglages, alias, historique d'usage, apprentissage, exclusions) avant d'ouvrir le sélecteur de fichiers. |
| F-73 | Observer l'espace sous le titre et la taille des icônes des résultats. | Un espace sépare le titre du premier résultat ; les photos/initiales et icônes sont plus petites (32 dp). |

## Non couvert aujourd'hui

- Pas de tests UI Compose de bout en bout (dessin/ML Kit, contacts réels, SAF, widget/tuile, appels) ; les dialogues principaux et le démarrage sont couverts par les tests instrumentés.
- Pas de test instrument réel de reconnaissance (qualité dépendante de l'écriture et du modèle ML Kit).
- P2 non implémentés (voir `FEATURES.md`) : IME, lanceur, défilement pendant le dessin, exclusion de contacts, synchronisation serveur, accessibilité.
