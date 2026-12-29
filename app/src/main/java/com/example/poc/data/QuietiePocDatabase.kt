package com.example.poc.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.poc.domain.OwnedSettingSnapshot
import com.example.poc.domain.OwnedSettingType
import com.example.poc.domain.ScheduleSpec
import kotlinx.coroutines.flow.Flow

/**
 * Tracks ONLY settings explicitly created or written by Quietie so
 * Compare-Before-Restore never overwrites external edits.
 */
@Entity(tableName = "owned_setting_changes")
data class OwnedSettingChangeEntity(
    @PrimaryKey val id: String,
    val settingType: String,
    val targetKey: String,
    val displayLabel: String,
    val originalValue: String?,
    val lastQuietieWrittenValue: String?,
    val active: Boolean,
    val updatedAtMillis: Long,
) {
    fun toDomain(): OwnedSettingSnapshot = OwnedSettingSnapshot(
        id = id,
        settingType = runCatching { OwnedSettingType.valueOf(settingType) }.getOrDefault(OwnedSettingType.ZEN_RULE),
        targetKey = targetKey,
        displayLabel = displayLabel,
        originalValue = originalValue,
        lastQuietieWrittenValue = lastQuietieWrittenValue,
        active = active,
        updatedAtMillis = updatedAtMillis,
    )

    companion object {
        fun fromDomain(s: OwnedSettingSnapshot): OwnedSettingChangeEntity = OwnedSettingChangeEntity(
            id = s.id,
            settingType = s.settingType.name,
            targetKey = s.targetKey,
            displayLabel = s.displayLabel,
            originalValue = s.originalValue,
            lastQuietieWrittenValue = s.lastQuietieWrittenValue,
            active = s.active,
            updatedAtMillis = s.updatedAtMillis,
        )
    }
}

/**
 * Local P1 diagnostic activity log ONLY.
 * Strictly zero notification text, zero titles, zero message bodies.
 */
@Entity(tableName = "poc_activity_logs")
data class PocActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val category: String,
    val targetLabel: String,
    val statusBadge: String,
    val summary: String,
)

@Entity(tableName = "poc_schedules")
data class PocScheduleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val profileId: String,
    val daysCsv: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val enabled: Boolean,
    val priorityOrder: Int,
) {
    fun toDomain(): ScheduleSpec = ScheduleSpec(
        id = id,
        name = name,
        profileId = profileId,
        days = daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet(),
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        enabled = enabled,
        priorityOrder = priorityOrder,
    )

    companion object {
        fun fromDomain(s: ScheduleSpec): PocScheduleEntity = PocScheduleEntity(
            id = s.id,
            name = s.name,
            profileId = s.profileId,
            daysCsv = s.days.sorted().joinToString(","),
            startMinuteOfDay = s.startMinuteOfDay,
            endMinuteOfDay = s.endMinuteOfDay,
            enabled = s.enabled,
            priorityOrder = s.priorityOrder,
        )
    }
}

/**
 * Stage C: Persistent Managed App rules (shared sound/haptic identity across profiles).
 */
@Entity(tableName = "managed_apps")
data class ManagedAppEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val monogram: String,
    val tintArgb: Long,
    val behaviorName: String,
    val soundName: String,
    val hapticName: String,
    val pinned: Boolean,
    val pausedByFreeCap: Boolean,
    val revision: Int,
    val sortOrder: Int,
)

/**
 * Stage C: Persistent Managed Contact rules (keyed by stable lookup URI / contact ID).
 */
@Entity(tableName = "managed_contacts")
data class ManagedContactEntity(
    @PrimaryKey val contactId: String,
    val displayName: String,
    val initial: String,
    val behaviorName: String,
    val isVip: Boolean,
    val ringtoneName: String,
    val hapticLabel: String,
    val pausedByFreeCap: Boolean,
    val revision: Int,
    val sortOrder: Int,
    val phoneNumber: String = "+174 · +85 5399 6457",
    val overrideSoundSettings: Boolean = false,
    val priorityLevel: Float = 0.42f,
    val hasActiveIndicator: Boolean = true,
    val avatarPath: String? = null,
    val avatarTintKey: String? = null,
    val systemContactName: String = "",
    val secondaryPhoneNumber: String = "",
    val relationshipTag: String = "",
    val personalNote: String = "",
    val repeatCallerBreakthrough: Boolean = false,
)

/**
 * Stage C: Persistent Profiles.
 * Built-in defaults are strictly Normal (read-only) and Quiet only — no pre-seeded Work/Sleep/Focus!
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val isReadOnly: Boolean,
    val subtitle: String,
    val otherAppsPolicy: String,
    val otherCallersPolicy: String,
    val revision: Int,
    val sortOrder: Int,
)

/**
 * Stage C: Revision-checked conflict resolution overrides (profile-scoped).
 */
@Entity(tableName = "conflict_decisions")
data class ConflictDecisionEntity(
    @PrimaryKey val id: String, // "$profileId|$appId|$personId"
    val profileId: String,
    val appId: String,
    val personId: String,
    val winnerBehaviorName: String,
    val appRuleRevision: Int,
    val personRuleRevision: Int,
    val updatedAtMillis: Long,
)

/**
 * Stage C: User-imported SAF audio references (no broad storage permissions).
 */
@Entity(tableName = "custom_audio_assets")
data class CustomAudioAssetEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val kind: String, // "NOTIFICATION" or "RINGTONE"
    val addedAtMillis: Long,
)

/**
 * Stage C: Per-widget target profile & duration configuration (WG-05).
 */
@Entity(tableName = "widget_configs")
data class WidgetConfigEntity(
    @PrimaryKey val widgetId: Int,
    val targetProfileId: String,
    val durationLabel: String,
)

@Dao
interface OwnedSettingChangeDao {
    @Query("SELECT * FROM owned_setting_changes WHERE active = 1 ORDER BY updatedAtMillis DESC")
    fun observeActive(): Flow<List<OwnedSettingChangeEntity>>

    @Query("SELECT * FROM owned_setting_changes WHERE active = 1 ORDER BY updatedAtMillis DESC")
    suspend fun getActiveOnce(): List<OwnedSettingChangeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OwnedSettingChangeEntity)

    @Query("UPDATE owned_setting_changes SET active = 0, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun markRestored(id: String, updatedAt: Long)

    @Query("DELETE FROM owned_setting_changes")
    suspend fun clearAll()
}

@Dao
interface PocActivityLogDao {
    @Query("SELECT * FROM poc_activity_logs ORDER BY timestampMillis DESC, id DESC LIMIT 100")
    fun observeRecent(): Flow<List<PocActivityLogEntity>>

    @Query("SELECT * FROM poc_activity_logs ORDER BY timestampMillis DESC, id DESC LIMIT 100")
    suspend fun getRecentOnce(): List<PocActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PocActivityLogEntity): Long

    @Query("DELETE FROM poc_activity_logs WHERE id NOT IN (SELECT id FROM poc_activity_logs ORDER BY timestampMillis DESC, id DESC LIMIT 100)")
    suspend fun trimToRetentionLimit()

    @Query("DELETE FROM poc_activity_logs")
    suspend fun clearAll()
}

@Dao
interface PocScheduleDao {
    @Query("SELECT * FROM poc_schedules ORDER BY priorityOrder ASC")
    fun observeAll(): Flow<List<PocScheduleEntity>>

    @Query("SELECT * FROM poc_schedules ORDER BY priorityOrder ASC")
    suspend fun getAllOnce(): List<PocScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PocScheduleEntity)

    @Query("DELETE FROM poc_schedules WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ManagedAppDao {
    @Query("SELECT * FROM managed_apps ORDER BY pinned DESC, sortOrder ASC, displayName ASC")
    fun observeAll(): Flow<List<ManagedAppEntity>>

    @Query("SELECT * FROM managed_apps ORDER BY pinned DESC, sortOrder ASC, displayName ASC")
    suspend fun getAllOnce(): List<ManagedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ManagedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ManagedAppEntity)

    @Query("DELETE FROM managed_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface ManagedContactDao {
    @Query("SELECT * FROM managed_contacts ORDER BY isVip DESC, sortOrder ASC, displayName ASC")
    fun observeAll(): Flow<List<ManagedContactEntity>>

    @Query("SELECT * FROM managed_contacts ORDER BY isVip DESC, sortOrder ASC, displayName ASC")
    suspend fun getAllOnce(): List<ManagedContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ManagedContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ManagedContactEntity)

    @Query("DELETE FROM managed_contacts WHERE contactId = :contactId")
    suspend fun deleteById(contactId: String)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllOnce(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: String)
}

@Dao
interface ConflictDecisionDao {
    @Query("SELECT * FROM conflict_decisions WHERE profileId = :profileId")
    suspend fun getForProfile(profileId: String): List<ConflictDecisionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ConflictDecisionEntity)

    @Query("DELETE FROM conflict_decisions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CustomAudioAssetDao {
    @Query("SELECT * FROM custom_audio_assets WHERE kind = :kind ORDER BY addedAtMillis DESC")
    fun observeByKind(kind: String): Flow<List<CustomAudioAssetEntity>>

    @Query("SELECT * FROM custom_audio_assets ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<CustomAudioAssetEntity>>

    @Query("SELECT * FROM custom_audio_assets ORDER BY addedAtMillis DESC")
    suspend fun getAllOnce(): List<CustomAudioAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomAudioAssetEntity)

    @Query("DELETE FROM custom_audio_assets WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)
}

@Dao
interface WidgetConfigDao {
    @Query("SELECT * FROM widget_configs WHERE widgetId = :widgetId")
    suspend fun getConfig(widgetId: Int): WidgetConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WidgetConfigEntity)
}

@Database(
    entities = [
        OwnedSettingChangeEntity::class,
        PocActivityLogEntity::class,
        PocScheduleEntity::class,
        ManagedAppEntity::class,
        ManagedContactEntity::class,
        ProfileEntity::class,
        ConflictDecisionEntity::class,
        CustomAudioAssetEntity::class,
        WidgetConfigEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class QuietiePocDatabase : RoomDatabase() {
    abstract fun ownedSettingChangeDao(): OwnedSettingChangeDao
    abstract fun activityLogDao(): PocActivityLogDao
    abstract fun scheduleDao(): PocScheduleDao
    abstract fun managedAppDao(): ManagedAppDao
    abstract fun managedContactDao(): ManagedContactDao
    abstract fun profileDao(): ProfileDao
    abstract fun conflictDecisionDao(): ConflictDecisionDao
    abstract fun customAudioAssetDao(): CustomAudioAssetDao
    abstract fun widgetConfigDao(): WidgetConfigDao

    companion object {
        const val DB_NAME = "quietie_poc.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `managed_apps` (
                        `packageName` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `monogram` TEXT NOT NULL,
                        `tintArgb` INTEGER NOT NULL,
                        `behaviorName` TEXT NOT NULL,
                        `soundName` TEXT NOT NULL,
                        `hapticName` TEXT NOT NULL,
                        `pinned` INTEGER NOT NULL,
                        `pausedByFreeCap` INTEGER NOT NULL,
                        `revision` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `managed_contacts` (
                        `contactId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `initial` TEXT NOT NULL,
                        `behaviorName` TEXT NOT NULL,
                        `isVip` INTEGER NOT NULL,
                        `ringtoneName` TEXT NOT NULL,
                        `hapticLabel` TEXT NOT NULL,
                        `pausedByFreeCap` INTEGER NOT NULL,
                        `revision` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`contactId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `profiles` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `isReadOnly` INTEGER NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `otherAppsPolicy` TEXT NOT NULL,
                        `otherCallersPolicy` TEXT NOT NULL,
                        `revision` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `conflict_decisions` (
                        `id` TEXT NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `appId` TEXT NOT NULL,
                        `personId` TEXT NOT NULL,
                        `winnerBehaviorName` TEXT NOT NULL,
                        `appRuleRevision` INTEGER NOT NULL,
                        `personRuleRevision` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_audio_assets` (
                        `uriString` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `addedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`uriString`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `widget_configs` (
                        `widgetId` INTEGER NOT NULL,
                        `targetProfileId` TEXT NOT NULL,
                        `durationLabel` TEXT NOT NULL,
                        PRIMARY KEY(`widgetId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `phoneNumber` TEXT NOT NULL DEFAULT '+174 · +85 5399 6457'")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `overrideSoundSettings` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `priorityLevel` REAL NOT NULL DEFAULT 0.42")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `hasActiveIndicator` INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `avatarPath` TEXT")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `avatarTintKey` TEXT")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `systemContactName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `secondaryPhoneNumber` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `relationshipTag` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `personalNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `managed_contacts` ADD COLUMN `repeatCallerBreakthrough` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `managed_contacts` SET `systemContactName` = `displayName` WHERE `systemContactName` = ''")
            }
        }

        @Volatile
        private var instance: QuietiePocDatabase? = null

        fun getInstance(context: Context): QuietiePocDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuietiePocDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
