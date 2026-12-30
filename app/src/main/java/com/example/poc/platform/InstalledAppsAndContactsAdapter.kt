package com.example.poc.platform

import android.Manifest
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat

data class InstalledLauncherApp(
    val packageName: String,
    val label: String,
    val resolveInfo: ResolveInfo? = null,
)

data class PickedContactRecord(
    val lookupUriString: String,
    val displayName: String,
    val phoneNumber: String,
    val currentCustomRingtone: String?,
    val isStarred: Boolean,
    val avatarPath: String? = null,
)

/**
 * Play-compliant installed launcher app discovery, zero-permission native contact/phone picker
 * resolver, ROLE_CALL_SCREENING check, optional READ_CONTACTS probe, and compare-before-restore helper.
 */
class InstalledAppsAndContactsAdapter(private val context: Context) {

    val avatarStore: ContactAvatarStore = ContactAvatarStore(context)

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
                InstalledLauncherApp(packageName = pkg, label = label, resolveInfo = info)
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
     * Grants temporary read permission directly to DISPLAY_NAME_PRIMARY + NUMBER + PHOTO_URI.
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
     * capturing display name, real phone number, and immediately caching a local copy of
     * the contact's portrait photo before the temporary picker URI grant expires.
     */
    fun resolvePickedContact(contactUri: Uri): PickedContactRecord? {
        // 1. Try Phone-table projection first (CommonDataKinds.Phone picker)
        val phoneProjection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.CUSTOM_RINGTONE,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        val fromPhone = runCatching {
            context.contentResolver.query(contactUri, phoneProjection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val contactIdIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val toneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CUSTOM_RINGTONE)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val photoUriIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val photoThumbIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val rawContactId = if (contactIdIdx >= 0) cursor.getLong(contactIdIdx) else -1L
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                val tone = if (toneIdx >= 0) cursor.getString(toneIdx) else null
                val starred = if (starIdx >= 0) cursor.getInt(starIdx) == 1 else false
                val photoUriStr = if (photoUriIdx >= 0) cursor.getString(photoUriIdx) else null
                val photoThumbStr = if (photoThumbIdx >= 0) cursor.getString(photoThumbIdx) else null
                val cachedAvatar = cacheContactPhoto(
                    targetContactId = contactUri.toString(),
                    photoUriString = photoUriStr,
                    photoThumbUriString = photoThumbStr,
                    numericContactId = rawContactId.takeIf { it > 0L },
                    contactRowUri = contactUri,
                )
                PickedContactRecord(
                    lookupUriString = contactUri.toString(),
                    displayName = name?.takeIf { it.isNotBlank() } ?: "Selected contact",
                    phoneNumber = number,
                    currentCustomRingtone = tone,
                    isStarred = starred,
                    avatarPath = cachedAvatar,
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
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
        )
        return runCatching {
            context.contentResolver.query(contactUri, contactsProjection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                val toneIdx = cursor.getColumnIndex(ContactsContract.Contacts.CUSTOM_RINGTONE)
                val starIdx = cursor.getColumnIndex(ContactsContract.Contacts.STARRED)
                val photoUriIdx = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_URI)
                val photoThumbIdx = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                val contactIdStr = if (idIdx >= 0) cursor.getString(idIdx) else null
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val tone = if (toneIdx >= 0) cursor.getString(toneIdx) else null
                val starred = if (starIdx >= 0) cursor.getInt(starIdx) == 1 else false
                val photoUriStr = if (photoUriIdx >= 0) cursor.getString(photoUriIdx) else null
                val photoThumbStr = if (photoThumbIdx >= 0) cursor.getString(photoThumbIdx) else null
                val phone = if (contactIdStr != null && isReadContactsGranted()) {
                    queryFirstPhoneForContactId(contactIdStr)
                } else {
                    ""
                }
                val cachedAvatar = cacheContactPhoto(
                    targetContactId = contactUri.toString(),
                    photoUriString = photoUriStr,
                    photoThumbUriString = photoThumbStr,
                    numericContactId = contactIdStr?.toLongOrNull(),
                    contactRowUri = contactUri,
                )
                PickedContactRecord(
                    lookupUriString = contactUri.toString(),
                    displayName = name?.takeIf { it.isNotBlank() } ?: "Selected contact",
                    phoneNumber = phone,
                    currentCustomRingtone = tone,
                    isStarred = starred,
                    avatarPath = cachedAvatar,
                )
            }
        }.getOrNull()
    }

    /**
     * Extracts and caches a contact photo directly from a freshly picked contact URI
     * (used when syncing an already-added contact via the zero-permission Contact Picker).
     */
    fun extractPhotoFromPickedContactUri(
        pickedContactUri: Uri,
        targetContactId: String,
        oldAvatarPath: String? = null,
    ): String? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        val fromPhone = runCatching {
            context.contentResolver.query(pickedContactUri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val cidIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val thumbIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val cid = if (cidIdx >= 0) cursor.getLong(cidIdx).takeIf { it > 0L } else null
                val photoStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                val thumbStr = if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
                cacheContactPhoto(
                    targetContactId = targetContactId,
                    photoUriString = photoStr,
                    photoThumbUriString = thumbStr,
                    numericContactId = cid,
                    contactRowUri = pickedContactUri,
                    oldAvatarPath = oldAvatarPath,
                )
            }
        }.getOrNull()
        if (fromPhone != null) return fromPhone

        val contactsProjection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
        )
        return runCatching {
            context.contentResolver.query(pickedContactUri, contactsProjection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val cidIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val photoIdx = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_URI)
                val thumbIdx = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                val cid = if (cidIdx >= 0) cursor.getLong(cidIdx).takeIf { it > 0L } else null
                val photoStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                val thumbStr = if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
                cacheContactPhoto(
                    targetContactId = targetContactId,
                    photoUriString = photoStr,
                    photoThumbUriString = thumbStr,
                    numericContactId = cid,
                    contactRowUri = pickedContactUri,
                    oldAvatarPath = oldAvatarPath,
                )
            }
        }.getOrNull()
    }

    /**
     * Attempts direct photo sync for an existing contact when `READ_CONTACTS` is granted.
     * Checks 3 lookup strategies so OEM dialers (ColorOS, OneUI, Pixel) always match:
     * 1. Saved contact URI (`contactId`)
     * 2. PhoneLookup by phone number (raw & digits-only)
     * 3. Contacts table match by `DISPLAY_NAME_PRIMARY`
     */
    fun trySilentSyncContactPhoto(
        contactId: String,
        phoneNumber: String,
        displayName: String = "",
        oldAvatarPath: String? = null,
    ): String? {
        if (!isReadContactsGranted()) return null

        // 1. Try stored content URI first
        val parsedUri = runCatching { Uri.parse(contactId) }.getOrNull()
        if (parsedUri != null && parsedUri.scheme == "content") {
            extractPhotoFromPickedContactUri(parsedUri, contactId, oldAvatarPath)?.let { return it }
        }

        // 2. Try PhoneLookup by raw phone number and normalized digits
        val phoneCandidates = listOf(
            phoneNumber.trim(),
            phoneNumber.filter { it.isDigit() || it == '+' },
        ).distinct().filter { it.length >= 4 }

        for (candidate in phoneCandidates) {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(candidate),
            )
            val fromPhone = runCatching {
                context.contentResolver.query(
                    lookupUri,
                    arrayOf(
                        ContactsContract.PhoneLookup._ID,
                        ContactsContract.PhoneLookup.PHOTO_URI,
                        ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val cidIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup._ID)
                        val photoIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_URI)
                        val thumbIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI)
                        val cid = if (cidIdx >= 0) cursor.getLong(cidIdx).takeIf { it > 0L } else null
                        val photoStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                        val thumbStr = if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
                        val cached = cacheContactPhoto(
                            targetContactId = contactId,
                            photoUriString = photoStr,
                            photoThumbUriString = thumbStr,
                            numericContactId = cid,
                            contactRowUri = null,
                            oldAvatarPath = oldAvatarPath,
                        )
                        if (cached != null) return@use cached
                    }
                    null
                }
            }.getOrNull()
            if (fromPhone != null) return fromPhone
        }

        // 3. Fallback: match by exact display name in Contacts table
        val cleanName = displayName.trim()
        if (cleanName.isNotBlank()) {
            val fromName = runCatching {
                context.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    arrayOf(
                        ContactsContract.Contacts._ID,
                        ContactsContract.Contacts.PHOTO_URI,
                        ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
                    ),
                    "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} = ?",
                    arrayOf(cleanName),
                    null,
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val cidIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                        val photoIdx = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_URI)
                        val thumbIdx = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                        val cid = if (cidIdx >= 0) cursor.getLong(cidIdx).takeIf { it > 0L } else null
                        val photoStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                        val thumbStr = if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
                        val cached = cacheContactPhoto(
                            targetContactId = contactId,
                            photoUriString = photoStr,
                            photoThumbUriString = thumbStr,
                            numericContactId = cid,
                            contactRowUri = null,
                            oldAvatarPath = oldAvatarPath,
                        )
                        if (cached != null) return@use cached
                    }
                    null
                }
            }.getOrNull()
            if (fromName != null) return fromName
        }

        return null
    }

    private fun cacheContactPhoto(
        targetContactId: String,
        photoUriString: String?,
        photoThumbUriString: String?,
        numericContactId: Long?,
        contactRowUri: Uri?,
        oldAvatarPath: String? = null,
    ): String? {
        // 1. High-resolution PHOTO_URI
        if (!photoUriString.isNullOrBlank()) {
            val uri = runCatching { Uri.parse(photoUriString) }.getOrNull()
            if (uri != null) {
                avatarStore.saveFromContentUri(uri, targetContactId, oldAvatarPath)?.let { return it }
            }
        }
        // 2. Thumbnail PHOTO_THUMBNAIL_URI
        if (!photoThumbUriString.isNullOrBlank()) {
            val uri = runCatching { Uri.parse(photoThumbUriString) }.getOrNull()
            if (uri != null) {
                avatarStore.saveFromContentUri(uri, targetContactId, oldAvatarPath)?.let { return it }
            }
        }
        // 3. Direct ContactsContract photo stream via numeric contact ID (high-res then thumbnail)
        if (numericContactId != null && numericContactId > 0L) {
            val baseContactUri = android.content.ContentUris.withAppendedId(
                ContactsContract.Contacts.CONTENT_URI,
                numericContactId,
            )
            openAndSaveContactPhotoStream(baseContactUri, targetContactId, oldAvatarPath)?.let { return it }

            // 4. Direct ContactsContract.Data Photo.PHOTO raw blob (OEM dialer fallback)
            queryContactPhotoBlob(numericContactId)?.let { blob ->
                avatarStore.saveFromBytes(blob, targetContactId, oldAvatarPath)?.let { return it }
            }
        }
        // 5. Direct photo stream on the returned picker URI itself
        if (contactRowUri != null) {
            openAndSaveContactPhotoStream(contactRowUri, targetContactId, oldAvatarPath)?.let { return it }
        }
        return null
    }

    private fun queryContactPhotoBlob(numericContactId: Long): ByteArray? {
        if (!isReadContactsGranted()) return null
        return runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Photo.PHOTO),
                "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(numericContactId.toString(), ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getBlob(0)?.takeIf { it.isNotEmpty() } else null
            }
        }.getOrNull()
    }

    private fun openAndSaveContactPhotoStream(
        uri: Uri,
        targetContactId: String,
        oldAvatarPath: String?,
    ): String? {
        for (preferHighRes in listOf(true, false)) {
            val bytes = runCatching {
                ContactsContract.Contacts.openContactPhotoInputStream(
                    context.contentResolver,
                    uri,
                    preferHighRes,
                )?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                avatarStore.saveFromBytes(bytes, targetContactId, oldAvatarPath)?.let { return it }
            }
        }
        return null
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
