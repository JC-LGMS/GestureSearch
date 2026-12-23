# SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
# SPDX-License-Identifier: AGPL-3.0-only
-keepnames class fr.jeancyrilp.gesturesearch.** { *; }

# WorkManager (transitif de ML Kit) initialise sa base Room par réflexion au démarrage :
# sans cette règle R8 supprime le constructeur sans argument de WorkDatabase_Impl et
# l'application plante au lancement en release seulement.
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}

# ML Kit découvre ses composants (dont RemoteModelManager) par réflexion via les métadonnées
# du manifeste : sans leur constructeur, R8 les retire et RemoteModelManager.getInstance()
# renvoie null en release.
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}
