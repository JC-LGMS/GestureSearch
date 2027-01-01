# Fonctionnalités — Gesture Search

Rechercher un contact, une appli ou un réglage en dessinant des lettres au doigt, sans clavier.
Tout se passe sur l'appareil ; aucun compte, aucune publicité.

## MVP (P0) — implémenté

### Saisie
- Résultats en haut de l'écran (remis en haut à chaque nouvelle recherche/effacement), séparateur orange dégradé de 4 dp, zone de dessin dédiée en bas : on trace une lettre au doigt ; la requête s'affiche en grand avec les candidats du dernier glyphe (corrections compactes juste en dessous). Chaque résultat montre la photo du contact (ou son initiale), l'icône de l'appli ou celle des réglages, et met en gras les lettres/chiffres correspondant à la recherche (alias inclus).
- Titre d'accueil adapté aux catégories actives : « Écrire pour trouver (contact, appli ou réglage) », ou seulement les catégories cochées.
- Un glyphe = un ou plusieurs traits ; une pause (500 ms par défaut) sépare deux glyphes. Le délai de pause ne court pas pendant qu'un trait est en cours (doigt posé), ce qui permet les lettres en plusieurs traits comme « B » sans reconnaissance prématurée.
- Premier lancement : choix guidé de la pause entre deux lettres (courte 350 ms / moyenne 500 ms / longue 650 ms) et des catégories recherchées (toutes par défaut), modifiables ensuite dans les réglages.
- Plusieurs lettres d'affilée sans attendre forment un même glyphe : ML Kit reconnaît l'ensemble comme une chaîne (« bonjour ») et la recherche filtre sur cette chaîne ou ses candidats.
- Gestes : glisser vers la gauche = effacer la dernière lettre ; vers le haut = espace. Un trait horizontal de gauche à droite reste un tracé manuscrit. Boutons « Espace » et « Effacer » en complément (tout effacer se fait par le bouton).
- Temps de pause entre deux lettres réglable par pas de 10 ms (200 à 1500 ms, défaut 500 ms).
- Espace entre le titre et le premier résultat ; icônes des résultats affichées en petit (32 dp).

### Reconnaissance (moteur)
- ML Kit Digital Ink Recognition, exécuté sur l'appareil (`fr.jeancyrilp.gesturesearch.recognition`).
- Modèle linguistique téléchargé une fois (~ 20 Mo), avec état visible : préparation (zone de dessin bloquée avec message) / prêt / échec. S'il est indisponible ou supprimé, la zone de dessin affiche le message et un lien « Télécharger le modèle » pour relancer le téléchargement.
- Plusieurs candidats par glyphe, avec un score ; toutes les interprétations plausibles d'un glyphe sont essayées par la recherche.
- Langue d'écriture choisie dans les réglages (défaut : langue du système, repli `en-US`) parmi les langues ML Kit vérifiées.

### Recherche
- Contacts de l'appareil (`READ_CONTACTS`), recherche « contient » insensible à la casse et aux accents.
- Correspondance sur les préfixes de mots, puis n'importe quelle position d'un mot ; plusieurs mots possibles (espace).
- Confusions manuscrites lettres/chiffres : O ↔ 0 ; i ↔ l ↔ 1 ; S ↔ 5 ; B ↔ 8 ; Z ↔ 2 ; G ↔ Q ↔ 6 ↔ 9.
- Classement : nom commençant par la requête d'abord, puis début de mot, puis présence ; à égalité, fréquence d'ouverture (apprise localement, sur l'appareil) puis ordre alphabétique.
- Applis installées (nom affiché, lancement) et raccourcis de réglages courants.
- Catégories activables/désactivables (contacts, applis, réglages) dans les réglages, placées en tête juste après la pause.
- Exclusion d'un résultat des recherches suivantes (bouton dans le dialogue d'appui long) ; « Liste des exclusions » dans les réglages (sous « Liste des alias ») ouvre une fenêtre indiquant la catégorie de chaque élément (Contact, Application, Réglage) pour le réintégrer.
- Dessin en direct sous le doigt et geste protégé des recompositions : une mise à jour des résultats pendant qu'on écrit ne casse plus la lettre en cours.

### Actions
- Un appui sur le nom d'un contact ouvre sa fiche Android ; le bouton « Appeler » appelle directement un contact à un seul numéro (permission téléphone demandée au premier appel, repli vers le clavier téléphonique si refusée).
- Contact avec plusieurs numéros : le choix affiche le libellé Android de chaque numéro (Mobile, Travail…) et permet d'appeler le numéro choisi.
- Boutons « Appeler » et « Message » sur la ligne d'un contact, avec icônes (téléphone et bulle de message) ; le message propose le SMS et, si elles sont installées, WhatsApp, Signal, Telegram et Snapchat avec leur icône (conversation par numéro pour WhatsApp, Signal et Telegram ; Snapchat ouvre l'appli après copie du numéro, avec message si la conversation par deep link est indisponible).
- Après un appel ou le choix d'un fournisseur de message, la requête dessinée est réinitialisée pour la recherche suivante.
- Un appui sur une appli l'ouvre ; un appui sur un réglage ouvre l'écran Android correspondant.

### Accès
- Raccourci statique (appui long sur l'icône de l'appli).
- Tuile dans les Réglages rapides (Android 7+).
- Rôle d'assistant par défaut (bouton dans les réglages, Android 10+, si disponible).

### Réglages & vie privée
- Réglages : pause, catégories de recherche en premier, épaisseur du trait, thème clair / sombre / système, langue d'écriture avec langue réellement utilisée par le modèle (ex. « Modèle utilisé : Français (fr-FR) »), gestion du modèle hors ligne, ascenseur visuel ; persistés localement et sauvegardés/restaurés uniquement par la sauvegarde manuelle (sauvegarde cloud automatique désactivée, transfert appareil-à-appareil autorisé).
- Le bouton d'ouverture des réglages est une icône d'engrenage en haut à droite.
- Sauvegarde / restauration manuelle complète (réglages, alias, historique d'usage, apprentissage, exclusions) dans un fichier texte via le sélecteur de fichiers Android, rétrocompatible avec les anciennes sauvegardes.
- Version affichée dans les réglages ; un appui ouvre le changelog par version.
- Icône d'aide à côté de la roue crantée : rappelle le fonctionnement (écriture, gestes, résultats, réglages, vie privée).
- Langue de l'application (système/français/anglais) ; si « Même que l'application » est choisi pour l'écriture, le modèle hors ligne de cette langue est téléchargé.
- Sauvegarde / restauration : au clic sur Sauvegarder ou Restaurer, une fenêtre propose des cases à cocher pour choisir les éléments (réglages, alias, historique d'usage, apprentissage, exclusions).
- « Liste des alias » et « Liste des exclusions » en tête des réglages, chacune ouvrant sa fenêtre au clic : voir, modifier/supprimer les alias ; réintégrer les éléments exclus.
- Effacer l'historique d'usage demande une confirmation. Le bouton Télécharger n'apparaît que si le modèle hors ligne n'est pas prêt.
- Permissions demandées au bon moment (contacts à l'activation de la catégorie / au premier lancement une seule fois, refus mémorisé ; téléphone à la première action) ; les listes se rechargent au retour dans l'application.
- Aucune donnée envoyée ni sauvegardée dans le cloud ; le réseau ne sert qu'à télécharger le modèle et ses mises à jour.
- Effacer l'historique d'usage local.

## P1 — implémenté

- Apprentissage de l'écriture : appuyer sur un autre candidat que le meilleur corrige le glyphe et mémorise la correction ; le candidat corrigé remonte aux reconnaissances suivantes ; rechoisir le meilleur candidat ML Kit efface la correction.
- Épaisseur du trait réglable (2 à 14 dp, pas de 0,5 dp).
- Gestion du modèle hors ligne : taille totale des modèles hors ligne affichée, suppression du modèle courant (mémorisée jusqu'au téléchargement explicite), retéléchargement (bouton Télécharger masqué quand le modèle est prêt).
- Alias par contact, appli ou réglage (appui long sur un résultat) ; l'alias est cherché comme le nom. L'appui long permet aussi de remettre à 0 la fréquence d'ouverture de l'élément s'il a déjà été utilisé (sans toucher aux alias/exclusions).
- Interface multilingue français / anglais (suit la langue du système ou le réglage « Langue de l'application », `values-en`).
- Widget unique redimensionnable de 1×1 à 2×1 horizontalement, fond dégradé orange de l'icône.
- Exclusions des recherches et liste des alias modifiables/supprimables dans les réglages.
- Documentation (fonctionnalités, tests, aide intégrée, changelog) disponible en français et en anglais.
- Icône adaptative en version miroir (écriture manuscrite d'un seul trait blanc qui forme la loupe : anneau, manche bouclé et signature à gauche, sur dégradé orange, variante monochrome), aussi affichée en haut à gauche de l'écran principal.
- La sauvegarde / restauration manuelle inclut tout : réglages (dont épaisseur et langue), alias, fréquences d'usage, apprentissage de l'écriture et exclusions, avec lecture des anciennes sauvegardes.
- Version automatique (`version.properties`) et release R8 + ressources réduites, APK nommés `GestureSearch-<version>-<variante>-<date>.apk`, signature release distincte de la debug.

## P2 (plus tard)

- Clavier manuscrit (IME) embarqué.
- Lanceur (mode écran d'accueil) ou assistant en surimpression.
- Défilement au doigt sur la liste des résultats pendant le dessin (comme Google Gesture Search).
- Exclusion avancée de contacts (masquage par niveau, profils pro/perso) — l'exclusion simple par résultat est déjà disponible.
- Synchronisation/export des fréquences et des alias dans une sauvegarde locale.
- Accessibilité : annonce des résultats, mode sans dessin pour TalkBack.

## Hors périmètre (assumé)

- Comptes cloud, publicité, télémétrie, synchronisation serveur.
- Reconnaissance hors ligne sans aucun modèle (les modèles ML Kit sont la brique retenue).
- iPhone / tablette : cible téléphone Android 8.0+ (minSdk 26).
