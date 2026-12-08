package com.example.poc.domain

import java.security.MessageDigest

/**
 * Pure-Kotlin salted SHA-256 verifier for Quietie's Author / Tester Paid-vs-Free mode.
 *
 * Security & Play Policy design:
 * - Never stores the raw author PIN in plaintext.
 * - Intended exclusively for debug / internal author verification (`BuildConfig.DEBUG`).
 *   Release builds shipped to Google Play disable local PIN overrides and rely strictly
 *   on Google Play Billing + Play Console License Testing / Promo Codes.
 */
object AuthorAccessGuard {

    private const val SALT_PREFIX = "quietie_author_v1:"
    private const val EXPECTED_SHA256_HEX =
        "a9ab37435b389d8d2b399656868bed8ad1bd1ee9e721bca5b8a4831b37579e1b"

    fun isAuthorTestingEnabled(isDebugBuild: Boolean): Boolean = isDebugBuild

    fun verifyCode(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return false
        val actualHex = sha256Hex(SALT_PREFIX + trimmed)
        return constantTimeEquals(actualHex, EXPECTED_SHA256_HEX)
    }

    internal fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
