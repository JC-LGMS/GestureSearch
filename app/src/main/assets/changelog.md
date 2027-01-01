# Changelog

## 0.35
- Aide intégrée mise à jour (fiche contact au toucher, boutons Appeler/Message et applis, appui long alias/exclusion/reset utilisation) ; documentation de tests et de build actualisée.

## 0.34
- Appui long sur un résultat déjà ouvert : nouveau bouton « Remettre l'utilisation à 0 » pour effacer son compteur de fréquence d'ouverture (sans toucher aux alias ni exclusions).

## 0.33
- Un appui sur le nom d'un contact ouvre sa fiche Android ; les boutons « Appeler » et « Message » conservent les actions directes (appel, choix du numéro et du fournisseur).

## 0.32
- Choix du message : les fournisseurs installés (SMS, WhatsApp, Signal, Telegram, Snapchat) passent sur plusieurs lignes (`FlowRow`) au lieu d'être masqués hors écran dans un défilement horizontal ; Telegram et Snapchat restent visibles.

## 0.31
- Icônes ajoutées pour les actions « Appeler » et « Message », le choix du numéro et les fournisseurs de messagerie (SMS, WhatsApp, Signal, Telegram, Snapchat).

## 0.30
- Après un appel ou le choix d'un fournisseur de message (SMS, WhatsApp, Signal, Telegram, Snapchat), la requête dessinée et les candidats sont réinitialisés pour la recherche suivante.

## 0.29
- Modèle supprimé : la suppression est mémorisée entre les relances (aucun retéléchargement automatique avant un appui explicite sur Télécharger).
- Appel en attente conservé pendant une rotation de l'écran lors de la demande de permission téléphone.
- Réglages : curseurs avec valeur locale et sauvegarde au relâchement (plus de réécritures/catalogue reconstruits à chaque pas) ; export de sauvegarde hors thread principal.
- Contacts : rechargement via `ContentObserver` (contacts) et broadcast de paquets (applis/messagerie) au lieu de tout relire à chaque retour ; photos de contact sous-échantillonnées dans le cache LRU.
- Langues d'écriture à source unique, alias normalisés une fois par version, tests unitaires et instrumentés ajoutés (`SettingsStoreTest`, état prêt des réglages).

## 0.28
- Tests instrumentés automatisés : smoke test de démarrage (`SmokeTest`) et tests Compose UI des dialogues (`UiFlowsTest` : onboarding par défaut, enregistrement/exclusion d'alias, réglages en préparation de modèle), exécutés sur émulateur API 37.

## 0.27
- Optimisation de la recherche : libellés normalisés une seule fois au chargement, instantanés des alias/usage/exclusions réutilisés entre requêtes, normalisation ASCII rapide pour la mise en gras.

## 0.26
- Confidentialité : sauvegarde cloud totalement exclue sur Android 12+ (`dataExtractionRules`), transfert appareil-à-appareil volontairement autorisé.
- Messagerie : numéro normalisé du contact utilisé en priorité pour WhatsApp/Signal/Telegram (repli pays SIM/réseau puis locale) ; Snapchat copie le numéro avant d'ouvrir l'appli ; un repli sur l'accueil affiche un message.
- Recherche : debounce et arrêt propre des scans annulés, libellés d'alias mis en cache par version, icônes/photos mises en cache LRU avec taille cible.
- Réglages : taille totale des modèles hors ligne calculée hors thread principal, barre de défilement dessinée sans recomposition à chaque pixel, raccourci « Consommation de données » masqué avant Android 9.
- Nettoyage : ressources et annotation inutiles supprimées, tests de construction d'URI/normalisation/annulation et smoke test instrumenté ajoutés.

## 0.25
- Contacts multi-numéros : affichage du libellé Android de chaque numéro (Mobile, Travail…) dans la liste et le choix du numéro.
- Bouton « Message » : propose le SMS et les applis installées parmi WhatsApp, Signal, Telegram et Snapchat, avec ouverture de la conversation par numéro pour WhatsApp, Signal et Telegram (Snapchat ouvre l'appli).

## 0.24
- Confidentialité : sauvegarde Android automatique désactivée (`allowBackup=false`), seules la sauvegarde/restauration manuelles transfèrent les données.
- Stabilité : fermeture des clients ML Kit (changement de langue, rotation), préparation du modèle non interrompue par annulation, suppression par langue, zone de dessin bloquée avec message pendant le chargement.
- Permissions : la permission Contacts n'est plus redemandée à chaque lancement après refus ; les listes se rechargent au retour dans l'application et après accord dans les réglages système.
- Dessin : résultats de reconnaissance obsolètes ignorés (plus de correction appliquée au mauvais glyphe), bouton Espace respectant le glyphe en attente, apprentissage réversible.
- Sauvegarde/restauration : parties choisies conservées pendant le sélecteur, lecture bornée hors thread principal, langues et tailles de modèle validées/localisées.
- Recherche accélérée (hors thread principal, normalisation unique) et sans explosion combinatoire ; dialogues défilants et correctifs d'interface.

## 0.23
- Correction du modèle toujours indisponible en release et du clic sans effet sur « Télécharger le modèle » : R8 retirait les constructeurs des composants ML Kit (`ComponentRegistrar`), `RemoteModelManager.getInstance()` renvoyait alors `null`. Règle ProGuard ajoutée pour conserver leurs constructeurs ; le téléchargement du modèle depuis la zone de dessin fonctionne.

## 0.22
- Modèle indisponible ou supprimé : la zone de dessin affiche le message et un lien « Télécharger le modèle » qui relance la préparation/téléchargement.

## 0.21
- Correction du plantage au lancement en release : WorkManager (dépendance transitive de ML Kit) ne retrouvait plus le constructeur de sa base Room après R8 ; règle ProGuard ajoutée pour conserver `<init>()` des `RoomDatabase`.

## 0.20
- Le séparateur entre les résultats et la zone de dessin reprend le dégradé orange de l'icône et passe à 4 dp.
- Version automatique et génération d'APK de release façon PressIA (R8 + ressources réduites, nommage daté, signature release distincte de la debug).

## 0.19
- Correction du dessin en plusieurs traits (ex. « B ») : le délai de pause ne court plus pendant qu'un trait est en cours, la lettre n'est plus reconnue au milieu du tracé.

## 0.18
- Liste des exclusions : catégorie précisée sous chaque élément (Contact, Application, Réglage).
- Réglages : les listes de choix de langue (application, écriture) deviennent des champs déroulants encadrés, avec flèche et coche de sélection.
- Espace réduit de moitié entre la requête reconnue et les corrections candidates, devenues compactes et cliquables.
- Résultats : les lettres/chiffres correspondant à la recherche sont en gras (accents, confusions manuscrites et alias compris).

## 0.17
- « Liste des exclusions » placée juste sous « Liste des alias » dans les réglages et ouverte dans une fenêtre au clic (avec « Réintégrer »).
- Dessin fiable pendant les mises à jour des résultats : le geste en cours n'est plus interrompu et le trait s'affiche en direct sous le doigt.

## 0.16
- Espace ajouté entre le titre et le premier résultat ; icônes des résultats plus petites.
- Le choix des éléments à sauvegarder/restaurer s'ouvre au clic sur Sauvegarder ou Restaurer (réglages, alias, historique d'usage, apprentissage, exclusions).
- Un seul widget, redimensionnable de 1×1 à 2×1, avec le fond dégradé orange de l'icône.
- Exclusion d'un résultat des recherches suivantes (dialogue d'appui long) ; liste des exclusions dans les réglages pour réintégrer un élément.
- « Liste des alias » dans les réglages pour voir, modifier ou supprimer les alias.
- Documentation et changelog disponibles en français et en anglais.

## 0.15
- Liste des résultats remise en haut à chaque nouvelle lettre/recherche et à l'effacement.
- Titre d'accueil adapté aux catégories actives (« Écrire pour trouver (contact, appli ou réglage) »).
- Réglages : aide à côté de la roue crantée ; ascenseur collé au bord droit ; sélecteurs de pause et d'épaisseur plus fins ; séparateurs légers entre blocs ; phrase d'astuce alias en premier et séparée ; bouton Télécharger masqué quand le modèle est prêt ; choix de la langue de l'application (celle du modèle suit) ; choix des éléments à sauvegarder/restaurer ; confirmation avant d'effacer l'historique d'usage.
- Photos de contacts (ou initiale) et icônes d'applis/réglages affichées dans les résultats.

## 0.14
- Bouton des réglages remplacé par une icône d'engrenage.
- Premier lancement : choix de la pause entre lettres (courte 350 ms, moyenne 500 ms, longue 650 ms) et des catégories de recherche (par défaut toutes), mémorisés et modifiables dans les réglages.
- Langue réellement utilisée par le modèle d'écriture affichée dans les réglages (ex. « Modèle utilisé : Français (fr-FR) »).
- Catégories de recherche remontées juste après la pause ; ascenseur visuel dans la fenêtre de réglage.
- Confusions manuscrites : O cherche aussi 0 ; i cherche aussi l et 1 ; S/5, B/8, Z/2, G/Q/6/9.

## 0.13
- Écriture continue : plusieurs lettres tracées d'affilée sans pause sont reconnues comme une chaîne (mot) et cherchées telles quelles ; l'apprentissage et la sauvegarde acceptent les candidats multi-lettres.

## 0.12
- Le tracé manuscrit horizontal de gauche à droite n'est plus interprété comme « tout effacer » : il est reconnu comme écriture (tout effacer reste disponible par le bouton Effacer).

## 0.11
- Écran principal réorganisé : résultats en haut, zone d'écriture manuscrite en bas.

## 0.10
- Version affichée en haut à droite du menu Réglages, sur la ligne du titre en plus petit, au format v0.10 ; un appui ouvre toujours le changelog.

## 0.9
- Icône appliquée en version miroir : loupe à droite, écriture manuscrite vers la gauche (icône et en-tête).

## 0.8
- Icône : écriture manuscrite d'un seul trait blanc qui forme la loupe (anneau, manche bouclé et signature), sur fond orange dégradé.

## 0.7
- Icône : loupe plus lisible (anneau fermé et manche net) avec le tracé au doigt à l'intérieur.

## 0.6
- Icône restylée : loupe et tracé de doigt en un seul trait blanc fin sur dégradé indigo vers bleu roi ; même style dans l'en-tête de l'application.

## 0.5
- Icône : tracé au doigt ondulé dans la loupe (remplace la lettre G), et icône affichée en haut à gauche de l'écran principal.

## 0.4
- Icône adaptative : loupe et lettre G tracée au doigt sur fond bleu dégradé.

## 0.3
- P1 : épaisseur du trait réglable, gestion du modèle hors ligne (taille, suppression, retéléchargement).
- Alias par contact, appli ou réglage (appui long sur un résultat).
- Apprentissage de l'écriture : un candidat corrigé remonte les fois suivantes et est mémorisé.
- Interface multilingue français / anglais (selon la langue du système).
- Widgets 1×1 et 2×1 ouvrant la recherche.
- Sauvegarde / restauration complète : réglages, alias, fréquences d'usage et apprentissage de l'écriture.

## 0.2
- Recherche complète : contacts (numéros multiples), applications installées et raccourcis de réglages Android.
- Reconnaissance par candidats : toutes les lettres plausibles d'un glyphe sont essayées, classement par préfixe puis fréquence d'usage locale.
- Gestes : glisser vers la gauche pour effacer la dernière lettre, vers la droite pour tout effacer, vers le haut pour un espace.
- Actions : appel direct (permission demandée au premier appel, repli vers le clavier téléphonique) et SMS ; ouverture des applis et réglages.
- Réglages : pause par pas de 10 ms (200–1500 ms), thème clair/sombre/système, langue d'écriture, catégories activables, sauvegarde/restauration manuelle, effacement de l'historique, rôle d'assistant.
- Accès : raccourci statique, tuile Réglages rapides, intention d'assistant.
- Tests unitaires du moteur de recherche, des gestes, de la sauvegarde des réglages et du changelog.

## 0.1
- Moteur de reconnaissance des caractères (ML Kit Digital Ink, modèles téléchargés sur l'appareil).
- Segmentation des traits avec pause réglable.
- Écran de test : dessin au doigt, candidats et score.
- Thème clair / sombre / système.
