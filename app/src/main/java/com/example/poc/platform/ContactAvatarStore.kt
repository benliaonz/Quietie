package com.example.poc.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * Local private avatar store for Quietie My People contacts.
 *
 * Copies picked contact photos and Android Photo Picker images into Quietie's private
 * `filesDir/contact_avatars/` directory as center-cropped 512×512 JPEGs so avatars:
 * - Never expire when temporary `ACTION_PICK` / `PickVisualMedia` URI grants end
 * - Automatically handle EXIF rotation via `ImageDecoder`
 * - Require zero broad storage permissions (Google Play compliant)
 */
class ContactAvatarStore(private val context: Context) {

    private val avatarDir: File
        get() = File(context.filesDir, AVATAR_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun saveFromContentUri(
        uri: Uri,
        contactId: String,
        oldAvatarPath: String? = null,
    ): String? {
        val decoded = runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            decodeScaledBitmap(source)
        }.getOrNull() ?: runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull() ?: return null

        return persistCroppedBitmap(decoded, contactId, oldAvatarPath)
    }

    fun saveFromBytes(
        bytes: ByteArray,
        contactId: String,
        oldAvatarPath: String? = null,
    ): String? {
        if (bytes.isEmpty()) return null
        val decoded = runCatching {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            decodeScaledBitmap(source)
        }.getOrNull() ?: runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull() ?: return null

        return persistCroppedBitmap(decoded, contactId, oldAvatarPath)
    }

    fun deleteAvatarFile(avatarPath: String?) {
        if (avatarPath.isNullOrBlank()) return
        bitmapCache.remove(avatarPath)
        runCatching {
            val file = File(avatarPath)
            val canonicalDir = avatarDir.canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(canonicalDir)) {
                file.delete()
            }
        }
    }

    private fun decodeScaledBitmap(source: ImageDecoder.Source): Bitmap {
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width.coerceAtLeast(1)
            val srcH = info.size.height.coerceAtLeast(1)
            val minDim = minOf(srcW, srcH)
            if (minDim > TARGET_SIZE_PX) {
                val scale = TARGET_SIZE_PX.toFloat() / minDim.toFloat()
                decoder.setTargetSize(
                    (srcW * scale).toInt().coerceAtLeast(1),
                    (srcH * scale).toInt().coerceAtLeast(1),
                )
            }
        }
    }

    private fun persistCroppedBitmap(
        raw: Bitmap,
        contactId: String,
        oldAvatarPath: String?,
    ): String? {
        val square = centerCropSquare(raw, TARGET_SIZE_PX)
        val outFile = File(avatarDir, "avatar_${shortHash(contactId)}_${System.currentTimeMillis()}.jpg")
        val saved = runCatching {
            FileOutputStream(outFile).use { fos ->
                square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            true
        }.getOrDefault(false)

        if (square !== raw) {
            runCatching { raw.recycle() }
        }
        if (!saved) {
            runCatching { outFile.delete() }
            runCatching { square.recycle() }
            return null
        }

        if (!oldAvatarPath.isNullOrBlank() && oldAvatarPath != outFile.absolutePath) {
            deleteAvatarFile(oldAvatarPath)
        }
        bitmapCache.put(outFile.absolutePath, square)
        return outFile.absolutePath
    }

    private fun centerCropSquare(source: Bitmap, targetSize: Int): Bitmap {
        val w = source.width
        val h = source.height
        val side = minOf(w, h)
        val left = (w - side) / 2
        val top = (h - side) / 2
        val cropped = if (left == 0 && top == 0 && w == h) {
            source
        } else {
            Bitmap.createBitmap(source, left, top, side, side)
        }
        return if (cropped.width != targetSize) {
            val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
            if (cropped !== source) runCatching { cropped.recycle() }
            scaled
        } else {
            cropped
        }
    }

    private fun shortHash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val AVATAR_DIR_NAME = "contact_avatars"
        private const val TARGET_SIZE_PX = 512
        private const val JPEG_QUALITY = 90

        private val bitmapCache = object : LruCache<String, Bitmap>(24) {}

        fun loadCachedBitmap(avatarPath: String?): Bitmap? {
            if (avatarPath.isNullOrBlank()) return null
            bitmapCache.get(avatarPath)?.let { cached ->
                if (!cached.isRecycled) return cached
                bitmapCache.remove(avatarPath)
            }
            val file = File(avatarPath)
            if (!file.exists()) return null
            val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
            bitmapCache.put(avatarPath, decoded)
            return decoded
        }
    }
}
