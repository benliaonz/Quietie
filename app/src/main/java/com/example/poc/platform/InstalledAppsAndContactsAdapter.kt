package com.example.poc.platform

import android.Manifest
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat

data class InstalledLauncherApp(
    val packageName: String,
    val label: String,
)

data class PickedContactRecord(
    val lookupUriString: String,
    val displayName: String,
    val phoneNumber: String,
    val currentCustomRingtone: String?,
    val isStarred: Boolean,
)

/**
 * Play-compliant installed launcher app discovery, zero-permission native contact/phone picker
 * resolver, ROLE_CALL_SCREENING check, optional READ_CONTACTS probe, and compare-before-restore helper.
 */
class InstalledAppsAndContactsAdapter(private val context: Context) {

    /**
     * Queries only visible launcher apps using Manifest `<queries>` (ACTION_MAIN + CATEGORY_LAUNCHER).
     * Does NOT require QUERY_ALL_PACKAGES.
     */
    fun queryLauncherApps(): List<InstalledLauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val pm = context.packageManager
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
                InstalledLauncherApp(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun isReadContactsGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isCallScreeningRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val rm = context.getSystemService(RoleManager::class.java)
            rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        }.getOrDefault(false)
    }

    fun createRequestCallScreeningRoleIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Zero-permission Android native Phone Contact Picker intent.
     * Grants temporary read permission directly to DISPLAY_NAME_PRIMARY + NUMBER.
     */
    fun createPickPhoneContactIntent(): Intent {
        return Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
    }

    fun isUsageAccessGranted(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        }.getOrDefault(AppOpsManager.MODE_DEFAULT)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Resolves a single contact returned by Android's zero-permission Phone/Contact picker,
     * capturing both display name and real phone number for per-caller screening rules.
     */
    fun resolvePickedContact(contactUri: Uri): PickedContactRecord? {
        // 1. Try Phone-table projection first (CommonDataKinds.Phone picker)
        val phoneProjection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.CUSTOM_RINGTONE,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )
        val fromPhone = runCatching {
            context.contentResolver.query(contactUri, phoneProjection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val toneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CUSTOM_RINGTONE)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                val tone = if (toneIdx >= 0) cursor.getString(toneIdx) else null
                val starred = if (starIdx >= 0) cursor.getInt(starIdx) == 1 else false
                PickedContactRecord(
                    lookupUriString = contactUri.toString(),
                    displayName = name?.takeIf { it.isNotBlank() } ?: "Selected contact",
                    phoneNumber = number,
                    currentCustomRingtone = tone,
                    isStarred = starred,
                )
            }
        }.getOrNull()
        if (fromPhone != null) return fromPhone

        // 2. Fallback: Contacts table projection (standard PickContact)
        val contactsProjection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.CUSTOM_RINGTONE,
            ContactsContract.Contacts.STARRED,
        )
        return runCatching {
            context.contentResolver.query(contactUri, contactsProjection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                val toneIdx = cursor.getColumnIndex(ContactsContract.Contacts.CUSTOM_RINGTONE)
                val starIdx = cursor.getColumnIndex(ContactsContract.Contacts.STARRED)
                val contactId = if (idIdx >= 0) cursor.getString(idIdx) else null
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val tone = if (toneIdx >= 0) cursor.getString(toneIdx) else null
                val starred = if (starIdx >= 0) cursor.getInt(starIdx) == 1 else false
                val phone = if (contactId != null && isReadContactsGranted()) {
                    queryFirstPhoneForContactId(contactId)
                } else {
                    ""
                }
                PickedContactRecord(
                    lookupUriString = contactUri.toString(),
                    displayName = name?.takeIf { it.isNotBlank() } ?: "Selected contact",
                    phoneNumber = phone,
                    currentCustomRingtone = tone,
                    isStarred = starred,
                )
            }
        }.getOrNull()
    }

    private fun queryFirstPhoneForContactId(contactId: String): String {
        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null,
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0).orEmpty().trim() else ""
            } ?: ""
        }.getOrDefault("")
    }

    fun readContactCustomRingtone(contactUriString: String): String? {
        if (!isReadContactsGranted()) return null
        val uri = runCatching { Uri.parse(contactUriString) }.getOrNull() ?: return null
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.Contacts.CUSTOM_RINGTONE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    /**
     * Reverts a contact's CUSTOM_RINGTONE only when WRITE_CONTACTS is available and
     * RestoreSafetyEngine has already confirmed currentValue == lastQuietieWrittenValue.
     */
    fun revertContactCustomRingtone(contactUriString: String, originalValue: String?): Boolean {
        val hasWrite = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasWrite) return false
        val uri = runCatching { Uri.parse(contactUriString) }.getOrNull() ?: return false
        val values = ContentValues().apply {
            if (originalValue == null) {
                putNull(ContactsContract.Contacts.CUSTOM_RINGTONE)
            } else {
                put(ContactsContract.Contacts.CUSTOM_RINGTONE, originalValue)
            }
        }
        return runCatching { context.contentResolver.update(uri, values, null, null) > 0 }
            .getOrDefault(false)
    }
}
