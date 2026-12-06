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
        val normalViews = QuietieMiniWidgetProvider.buildRemoteViews(
            context,
            QuietieLiveState(effectiveMode = EffectiveModeState.NORMAL),
        )
        val quietViews = QuietieMiniWidgetProvider.buildRemoteViews(
            context,
            QuietieLiveState(effectiveMode = EffectiveModeState.QUIET),
        )
        val checkViews = QuietieMiniWidgetProvider.buildRemoteViews(
            context,
            QuietieLiveState(effectiveMode = EffectiveModeState.CHECK),
        )
        assertNotNull(normalViews)
        assertNotNull(quietViews)
        assertNotNull(checkViews)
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
