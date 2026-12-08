package com.example.poc

import com.example.poc.domain.AuthorAccessGuard
import com.example.poc.platform.QuietieCallScreeningService
import com.example.poc.platform.QuietieSoundSynthesizer
import com.example.stagea.QuietiePreviewFixtures
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietieFixesUnitTest {

    @Test
    fun authorAccessGuard_verifiesUniqueCodeAndBlocksReleaseBuilds() {
        assertTrue(AuthorAccessGuard.verifyCode("509923"))
        assertTrue(AuthorAccessGuard.verifyCode(" 509923 "))
        assertFalse(AuthorAccessGuard.verifyCode("000000"))
        assertFalse(AuthorAccessGuard.verifyCode("509924"))
        assertFalse(AuthorAccessGuard.verifyCode(""))
        assertTrue(AuthorAccessGuard.isAuthorTestingEnabled(isDebugBuild = true))
        assertFalse(AuthorAccessGuard.isAuthorTestingEnabled(isDebugBuild = false))
    }

    @Test
    fun callScreening_phoneNumbersMatchAcrossCountryCodesAndFormatting() {
        assertTrue(QuietieCallScreeningService.phoneNumbersMatch("+86 138-0013-8000", "13800138000"))
        assertTrue(QuietieCallScreeningService.phoneNumbersMatch("+1 (415) 555-0199", "415-555-0199"))
        assertTrue(QuietieCallScreeningService.phoneNumbersMatch("+65 9123 4567", "91234567"))
        assertFalse(QuietieCallScreeningService.phoneNumbersMatch("+65 9123 4567", "91234568"))
        assertFalse(QuietieCallScreeningService.phoneNumbersMatch("", "13800138000"))
        assertFalse(QuietieCallScreeningService.phoneNumbersMatch("123", "123"))
    }

    @Test
    fun soundSynthesizer_resolvesAllUiTonesRingtonesAndLegacyAliases() {
        QuietiePreviewFixtures.notificationTones.forEach { (name, _) ->
            assertNotNull("Expected notification tone spec for $name", QuietieSoundSynthesizer.findSpec(name, isRingtone = false))
        }
        QuietiePreviewFixtures.ringtones.forEach { (name, _) ->
            assertNotNull("Expected ringtone spec for $name", QuietieSoundSynthesizer.findSpec(name, isRingtone = true))
        }
        listOf("Amber", "Amber Horizon", "Dew", "Bloom", "Breeze Loop", "Pearl Chime").forEach { legacy ->
            assertNotNull("Expected legacy alias spec for $legacy", QuietieSoundSynthesizer.findSpec(legacy, isRingtone = true))
        }
    }
}
