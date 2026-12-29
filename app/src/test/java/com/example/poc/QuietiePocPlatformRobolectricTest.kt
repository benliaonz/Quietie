package com.example.poc

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.poc.data.OwnedSettingChangeEntity
import com.example.poc.data.PocActivityLogEntity
import com.example.poc.data.QuietieLiveState
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.domain.CapabilityStatus
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.platform.AudioHapticPocAdapter
import com.example.poc.platform.DndZenRuleAdapter
import com.example.poc.platform.InstalledAppsAndContactsAdapter
import com.example.poc.platform.PocCapabilityProbe
import com.example.poc.platform.QuietieMiniWidgetProvider
import com.example.poc.platform.QuietiePocCoordinator
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietiePocPlatformRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: QuietiePocDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QuietiePocDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomDatabasePersistsTrimsAndClearsP1ActivityLogsAndOwnedSettings() = runTest {
        val logDao = db.activityLogDao()
        repeat(105) { idx ->
            logDao.insert(
                PocActivityLogEntity(
                    timestampMillis = 1_000L + idx,
                    category = "LISTENER",
                    targetLabel = "com.example.app$idx",
                    statusBadge = "Observed (P1)",
                    summary = "Package metadata only #$idx",
                ),
            )
        }
        logDao.trimToRetentionLimit()
        val recent = logDao.getRecentOnce()
        assertEquals(100, recent.size)

        logDao.clearAll()
        assertTrue(logDao.getRecentOnce().isEmpty())

        val snapDao = db.ownedSettingChangeDao()
        snapDao.upsert(
            OwnedSettingChangeEntity(
                id = "zen_1",
                settingType = "ZEN_RULE",
                targetKey = "rule_1",
                displayLabel = "Quietie Zen Rule",
                originalValue = null,
                lastQuietieWrittenValue = "ENABLED",
                active = true,
                updatedAtMillis = 5_000L,
            ),
        )
        assertEquals(1, snapDao.getActiveOnce().size)
        snapDao.markRestored("zen_1", 6_000L)
        assertTrue(snapDao.getActiveOnce().isEmpty())
    }

    @Test
    fun dndAdapterDeniesGracefullyWhenPolicyAccessMissing() {
        val adapter = DndZenRuleAdapter(context)
        assertFalse(adapter.isPolicyAccessGranted())
        val outcome = adapter.enableQuietRule(existingOwnedRuleId = null)
        assertFalse(outcome.applied)
        assertFalse(outcome.verifiedActive)
        assertEquals(CapabilityStatus.LIMITED, outcome.capabilityStatus)
    }

    @Test
    fun capabilityProbeReportsHonestStatusesAndUnsupportedPerContactMessaging() {
        val probe = PocCapabilityProbe(
            context = context,
            dndAdapter = DndZenRuleAdapter(context),
            audioHapticAdapter = AudioHapticPocAdapter(context),
            appsContactsAdapter = InstalledAppsAndContactsAdapter(context),
        )
        val report = probe.buildCapabilityReport()
        assertTrue(report.size >= 8)

        val perContactUnsupported = report.first { it.id == "poc_per_contact_vibration_messaging" }
        assertEquals(CapabilityStatus.UNSUPPORTED, perContactUnsupported.status)

        val dndItem = report.first { it.id == "poc_dnd_zen_rule" }
        assertEquals(CapabilityStatus.LIMITED, dndItem.status)
    }

    @Test
    fun hapticPatternSpecsHaveValidMatchingTimingsAndAmplitudes() {
        assertEquals(8, HapticPatternSpec.entries.size)
        HapticPatternSpec.entries.forEach { spec ->
            assertEquals(spec.timingsMs.size, spec.amplitudes.size)
            assertTrue(spec.timingsMs.all { it >= 0L })
            assertTrue(spec.amplitudes.all { it in 0..255 })
        }
    }

    @Test
    fun widgetRemoteViewsRenderDistinctStatesWithoutColorAlone() {
        com.example.poc.platform.QuietieWidgetLocale.saveLanguageCode(context, "ZH_CN")
        val states = listOf(
            QuietieLiveState(effectiveMode = EffectiveModeState.NORMAL),
            QuietieLiveState(effectiveMode = EffectiveModeState.QUIET),
            QuietieLiveState(effectiveMode = EffectiveModeState.CHECK),
        )
        val parent = android.widget.FrameLayout(context)
        com.example.ui.theme.QuietieThemeMode.entries.forEach { mode ->
            com.example.poc.platform.QuietieWidgetLocale.saveThemeModeName(context, mode.name)
            val expectedSpec = com.example.poc.platform.QuietieWidgetThemeRenderer.specFor(mode)
            states.forEach { state ->
                val mini = QuietieMiniWidgetProvider.buildRemoteViews(context, state)
                val classic = com.example.poc.platform.QuietieClassicWidgetProvider.buildRemoteViews(context, state)
                val profiles = com.example.poc.platform.QuietieProfilesWidgetProvider.buildRemoteViews(context, state, null, null)
                listOf(mini, classic, profiles).forEach { rv ->
                    val parcel = android.os.Parcel.obtain()
                    rv.writeToParcel(parcel, 0)
                    val sizeBytes = parcel.dataSize()
                    assertTrue("RemoteViews parcel too large ($sizeBytes bytes) for $mode/$state", sizeBytes < 16_384)
                    parcel.setDataPosition(0)
                    val recreated = android.widget.RemoteViews.CREATOR.createFromParcel(parcel)
                    parcel.recycle()
                    val inflated = recreated.apply(context, parent)
                    assertNotNull(inflated)
                    if (state.effectiveMode == EffectiveModeState.QUIET) {
                        val miniLabel = inflated.findViewById<android.widget.TextView>(com.example.R.id.widget_label)
                        if (miniLabel != null) {
                            assertEquals("安静", miniLabel.text.toString())
                            assertEquals(expectedSpec.textQuietAccent, miniLabel.currentTextColor)
                        }
                        val deckHeader = inflated.findViewById<android.widget.TextView>(com.example.R.id.widget_profiles_header)
                        if (deckHeader != null) {
                            assertEquals("安静模式", deckHeader.text.toString())
                            assertEquals(expectedSpec.textPrimary, deckHeader.currentTextColor)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun coordinatorTogglesToCheckWhenDndAccessMissingAndDebouncesRapidTaps() = runTest {
        val coordinator = QuietiePocCoordinator(context)
        val first = coordinator.toggleMode(source = "Test Widget", nowMillis = 10_000L)
        assertEquals(EffectiveModeState.CHECK, first.liveState.effectiveMode)
        assertTrue(first.requiresHealthCheck)
        assertFalse(first.debounced)

        // Rapid second tap within 400ms debounce window is safely ignored
        val second = coordinator.toggleMode(source = "Test Widget", nowMillis = 10_150L)
        assertTrue(second.debounced)
        assertEquals(EffectiveModeState.CHECK, second.liveState.effectiveMode)
    }
}
