// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings as AndroidSettings
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import fr.jeancyrilp.gesturesearch.R
import java.util.Locale

fun hasReadContacts(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED

/** Contacts ayant au moins un numéro, groupés par contact (noms et numéros dédoublonnés). */
fun loadContacts(context: Context): List<SearchItem.Contact> {
    if (!hasReadContacts(context)) return emptyList()
    data class Entry(
        val name: String,
        var photoUri: String? = null,
        val numbers: MutableList<ContactNumber> = mutableListOf(),
    )

    val entries = LinkedHashMap<Long, Entry>()
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        ContactsContract.CommonDataKinds.Phone.TYPE,
        ContactsContract.CommonDataKinds.Phone.LABEL,
        ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
    )
    context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        projection,
        null,
        null,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC",
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val contactId = cursor.getLong(0)
            val name = cursor.getString(1)?.trim().orEmpty()
            val number = cursor.getString(2)?.trim().orEmpty()
            val photo = cursor.getString(3)?.takeIf { it.isNotBlank() }
            if (name.isEmpty() || number.isEmpty()) continue
            val entry = entries.getOrPut(contactId) { Entry(name) }
            if (entry.photoUri == null && photo != null) entry.photoUri = photo
            val digits = number.filter { it.isDigit() }
            if (entry.numbers.none { it.number.filter { c -> c.isDigit() } == digits }) {
                val type = cursor.getInt(4)
                val customLabel = cursor.getString(5)
                val normalized = cursor.getString(6)?.trim().orEmpty()
                val label = ContactsContract.CommonDataKinds.Phone
                    .getTypeLabel(context.resources, type, customLabel)
                    .toString()
                    .trim()
                entry.numbers += ContactNumber(number, label, normalized)
            }
        }
    }
    return entries.map { (contactId, entry) ->
        SearchItem.Contact(
            id = "contact:$contactId",
            label = entry.name,
            numbers = entry.numbers.toList(),
            contactUri = android.content.ContentUris.withAppendedId(
                ContactsContract.Contacts.CONTENT_URI,
                contactId,
            ).toString(),
            photoUri = entry.photoUri,
        )
    }
}

/** Applis lançables (hors Gesture Search elle-même). */
fun loadApps(context: Context): List<SearchItem.App> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map {
            SearchItem.App(
                id = "app:${it.activityInfo.packageName}",
                label = it.loadLabel(pm).toString(),
                packageName = it.activityInfo.packageName,
            )
        }
        .distinctBy { it.id }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

/** Raccourcis vers les réglages courants d'Android. */
fun loadSettingShortcuts(context: Context): List<SearchItem.SettingShortcut> {
    val shortcuts = mutableListOf(
        Triple("wifi", R.string.setting_wifi, AndroidSettings.ACTION_WIFI_SETTINGS),
        Triple("bluetooth", R.string.setting_bluetooth, AndroidSettings.ACTION_BLUETOOTH_SETTINGS),
        Triple("network", R.string.setting_network, AndroidSettings.ACTION_WIRELESS_SETTINGS),
        Triple("display", R.string.setting_display, AndroidSettings.ACTION_DISPLAY_SETTINGS),
        Triple("sound", R.string.setting_sound, AndroidSettings.ACTION_SOUND_SETTINGS),
        Triple("sync", R.string.setting_sync, AndroidSettings.ACTION_SYNC_SETTINGS),
        Triple("battery", R.string.setting_battery, AndroidSettings.ACTION_BATTERY_SAVER_SETTINGS),
        Triple("location", R.string.setting_location, AndroidSettings.ACTION_LOCATION_SOURCE_SETTINGS),
        Triple("security", R.string.setting_security, AndroidSettings.ACTION_SECURITY_SETTINGS),
        Triple("privacy", R.string.setting_privacy, AndroidSettings.ACTION_PRIVACY_SETTINGS),
        Triple("apps", R.string.setting_apps, AndroidSettings.ACTION_APPLICATION_SETTINGS),
        Triple("storage", R.string.setting_storage, AndroidSettings.ACTION_INTERNAL_STORAGE_SETTINGS),
        Triple("date", R.string.setting_date, AndroidSettings.ACTION_DATE_SETTINGS),
        Triple("language", R.string.setting_language, AndroidSettings.ACTION_LOCALE_SETTINGS),
        Triple("accessibility", R.string.setting_accessibility, AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS),
        Triple("airplane", R.string.setting_airplane, AndroidSettings.ACTION_AIRPLANE_MODE_SETTINGS),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        shortcuts.add(2, Triple("data", R.string.setting_data, dataUsageSettingsAction()))
    }
    return shortcuts.map { (key, labelRes, action) ->
        SearchItem.SettingShortcut("setting:$key", context.getString(labelRes), action)
    }
}

@RequiresApi(Build.VERSION_CODES.P)
private fun dataUsageSettingsAction(): String = AndroidSettings.ACTION_DATA_USAGE_SETTINGS

/** Applis de messagerie installées parmi celles gérées par l'application. */
fun loadInstalledMessagingApps(context: Context): List<MessagingApp> =
    MessagingApp.entries.filter { app ->
        runCatching { context.packageManager.getLaunchIntentForPackage(app.packageName) }
            .getOrNull() != null
    }

private fun phoneCountryIso(context: Context): String {
    val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    val candidates = listOf(
        runCatching { telephony?.networkCountryIso }.getOrNull(),
        runCatching { telephony?.simCountryIso }.getOrNull(),
        Locale.getDefault().country,
    )
    return candidates.firstOrNull { !it.isNullOrBlank() }?.uppercase(Locale.ROOT).orEmpty()
}

internal fun contactMessagingDigits(contactNumber: ContactNumber, countryIso: String): String {
    val normalized = contactNumber.normalizedNumber.filter { it.isDigit() }
    if (normalized.isNotEmpty()) return normalized
    val e164 = runCatching {
        android.telephony.PhoneNumberUtils.formatNumberToE164(contactNumber.number, countryIso)
    }.getOrNull()
    return (e164 ?: contactNumber.number).filter { it.isDigit() }
}

internal fun messagingUri(app: MessagingApp, digits: String): String? = when (app) {
    MessagingApp.WhatsApp -> "https://wa.me/$digits"
    MessagingApp.Signal -> "sgnl://signal.me/#p/+$digits"
    MessagingApp.Telegram -> "tg://resolve?phone=$digits"
    MessagingApp.Snapchat -> null
}

/** Ouvre la conversation dans l'appli si possible, sinon l'appli elle-même. */
fun openMessagingApp(context: Context, app: MessagingApp, number: ContactNumber): MessagingOpenResult {
    val digits = contactMessagingDigits(number, phoneCountryIso(context))
    val uri = messagingUri(app, digits)
    if (uri != null) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(app.packageName)
        if (runCatching { context.startActivity(intent) }.isSuccess) return MessagingOpenResult.ChatOpened
    }
    val launch = runCatching { context.packageManager.getLaunchIntentForPackage(app.packageName) }
        .getOrNull() ?: return MessagingOpenResult.Failed
    return if (runCatching { context.startActivity(launch) }.isSuccess) {
        MessagingOpenResult.AppOpened
    } else {
        MessagingOpenResult.Failed
    }
}

fun buildDialIntent(number: String): Intent =
    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}"))

fun buildCallIntent(number: String): Intent =
    Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(number)}"))

fun buildSmsIntent(number: String): Intent =
    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}"))
