package com.example.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_presets")
data class UserPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryName: String,
    val primaryToneId: String,
    val secondaryToneId: String,
    val playModeName: String,
    val splitNote: Int,
    val octaveShift: Int,
    val transpose: Int,
    val effectsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val durationMs: Long,
    val bpm: Int,
    val toneName: String,
    val wavPath: String,
    val midiPath: String,
    val eventCount: Int,
    val tracksSummary: String,
    val createdAt: Long = System.currentTimeMillis(),
    val fileSizeBytes: Long = 0L,
    val format: String = "WAV",
    val exportedUri: String = "",
    val folder: String = "MyMusicStudio"
)

@Entity(tableName = "favorite_tones")
data class FavoriteToneEntity(
    @PrimaryKey val toneId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_tones")
data class RecentToneEntity(
    @PrimaryKey val toneId: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "midi_mappings")
data class MidiMappingEntity(
    @PrimaryKey val targetKey: String,
    val label: String,
    val ccNumber: Int
)

@Entity(tableName = "pad_presets")
data class PadPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val padsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "setlist_entries")
data class SetlistEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val presetId: String,
    val toneId: String,
    val bpm: Int,
    val keySignature: String,
    val sceneMode: String,
    val notes: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "synth_patches")
data class SynthPatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val engineMode: String,
    val configJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "practice_records")
data class PracticeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: String,
    val title: String,
    val scorePct: Int,
    val accuracyPct: Int,
    val durationSec: Int,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sequencer_projects")
data class SequencerProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bpm: Int,
    val timeSignature: String,
    val folder: String,
    val dataJson: String,
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_packs")
data class DownloadedPackEntity(
    @PrimaryKey val packId: String,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_songs")
data class FavoriteSongEntity(
    @PrimaryKey val songId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_songs")
data class RecentSongEntity(
    @PrimaryKey val songId: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_songs")
data class CustomSongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val bpm: Int,
    val eventsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "studio_configs")
data class StudioConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val configJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_collections")
data class CustomCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val toneIdsCsv: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SynthDao {
    @Query("SELECT * FROM user_presets ORDER BY createdAt DESC")
    fun observePresets(): Flow<List<UserPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: UserPresetEntity): Long

    @Query("UPDATE user_presets SET name = :newName WHERE id = :id")
    suspend fun renamePreset(id: Long, newName: String)

    @Query("DELETE FROM user_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)

    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun observeRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(rec: RecordingEntity): Long

    @Query("UPDATE recordings SET title = :newTitle WHERE id = :id")
    suspend fun renameRecording(id: Long, newTitle: String)

    @Query("UPDATE recordings SET exportedUri = :exportedUri, format = :format WHERE id = :id")
    suspend fun updateRecordingExportInfo(id: Long, exportedUri: String, format: String)

    @Query("UPDATE recordings SET fileSizeBytes = :fileSizeBytes WHERE id = :id")
    suspend fun updateRecordingSize(id: Long, fileSizeBytes: Long)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecording(id: Long)

    @Query("SELECT toneId FROM favorite_tones ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(item: FavoriteToneEntity)

    @Query("DELETE FROM favorite_tones WHERE toneId = :toneId")
    suspend fun removeFavorite(toneId: String)

    @Query("SELECT toneId FROM recent_tones ORDER BY playedAt DESC LIMIT 12")
    fun observeRecent(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecent(item: RecentToneEntity)

    @Query("SELECT * FROM midi_mappings")
    fun observeMidiMappings(): Flow<List<MidiMappingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMidiMapping(mapping: MidiMappingEntity)

    @Query("SELECT * FROM pad_presets ORDER BY createdAt DESC")
    fun observePadPresets(): Flow<List<PadPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPadPreset(preset: PadPresetEntity): Long

    @Query("DELETE FROM pad_presets WHERE id = :id")
    suspend fun deletePadPreset(id: Long)

    // Setlists
    @Query("SELECT * FROM setlist_entries ORDER BY sortOrder ASC, createdAt DESC")
    fun observeSetlist(): Flow<List<SetlistEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetlistEntry(entry: SetlistEntryEntity): Long

    @Query("DELETE FROM setlist_entries WHERE id = :id")
    suspend fun deleteSetlistEntry(id: Long)

    // Synth Patches
    @Query("SELECT * FROM synth_patches ORDER BY createdAt DESC")
    fun observeSynthPatches(): Flow<List<SynthPatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSynthPatch(patch: SynthPatchEntity): Long

    @Query("DELETE FROM synth_patches WHERE id = :id")
    suspend fun deleteSynthPatch(id: Long)

    // Practice History
    @Query("SELECT * FROM practice_records ORDER BY completedAt DESC LIMIT 50")
    fun observePracticeRecords(): Flow<List<PracticeRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPracticeRecord(record: PracticeRecordEntity): Long

    @Query("DELETE FROM practice_records")
    suspend fun clearPracticeRecords()

    // Sequencer Projects
    @Query("SELECT * FROM sequencer_projects ORDER BY updatedAt DESC")
    fun observeSequencerProjects(): Flow<List<SequencerProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSequencerProject(project: SequencerProjectEntity): Long

    @Query("DELETE FROM sequencer_projects WHERE id = :id")
    suspend fun deleteSequencerProject(id: Long)

    // Expansion Sound Packs
    @Query("SELECT packId FROM downloaded_packs ORDER BY installedAt DESC")
    fun observeInstalledPacks(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markPackInstalled(item: DownloadedPackEntity)

    @Query("DELETE FROM downloaded_packs WHERE packId = :packId")
    suspend fun markPackRemoved(packId: String)

    // Favorite & Recent Songs + Custom Imported MIDI Songs
    @Query("SELECT songId FROM favorite_songs ORDER BY addedAt DESC")
    fun observeFavoriteSongs(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavoriteSong(item: FavoriteSongEntity)

    @Query("DELETE FROM favorite_songs WHERE songId = :songId")
    suspend fun removeFavoriteSong(songId: String)

    @Query("SELECT songId FROM recent_songs ORDER BY playedAt DESC LIMIT 12")
    fun observeRecentSongs(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentSong(item: RecentSongEntity)

    @Query("SELECT * FROM custom_songs ORDER BY createdAt DESC")
    fun observeCustomSongs(): Flow<List<CustomSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomSong(song: CustomSongEntity)

    @Query("DELETE FROM custom_songs WHERE id = :id")
    suspend fun deleteCustomSong(id: String)

    // Studio Configurations
    @Query("SELECT * FROM studio_configs ORDER BY createdAt DESC")
    fun observeStudioConfigs(): Flow<List<StudioConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudioConfig(config: StudioConfigEntity): Long

    @Query("DELETE FROM studio_configs WHERE id = :id")
    suspend fun deleteStudioConfig(id: Long)

    // Custom Instrument Collections
    @Query("SELECT * FROM custom_collections ORDER BY createdAt DESC")
    fun observeCustomCollections(): Flow<List<CustomCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCollection(collection: CustomCollectionEntity): Long

    @Query("UPDATE custom_collections SET toneIdsCsv = :csv WHERE id = :id")
    suspend fun updateCollectionTones(id: Long, csv: String)

    @Query("DELETE FROM custom_collections WHERE id = :id")
    suspend fun deleteCustomCollection(id: Long)
}

@Database(
    entities = [
        UserPresetEntity::class,
        RecordingEntity::class,
        FavoriteToneEntity::class,
        RecentToneEntity::class,
        MidiMappingEntity::class,
        PadPresetEntity::class,
        SetlistEntryEntity::class,
        SynthPatchEntity::class,
        PracticeRecordEntity::class,
        SequencerProjectEntity::class,
        DownloadedPackEntity::class,
        FavoriteSongEntity::class,
        RecentSongEntity::class,
        CustomSongEntity::class,
        StudioConfigEntity::class,
        CustomCollectionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class SynthDatabase : RoomDatabase() {
    abstract fun synthDao(): SynthDao

    companion object {
        @Volatile private var instance: SynthDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recordings ADD COLUMN fileSizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE recordings ADD COLUMN format TEXT NOT NULL DEFAULT 'WAV'")
                db.execSQL("ALTER TABLE recordings ADD COLUMN exportedUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recordings ADD COLUMN folder TEXT NOT NULL DEFAULT 'MyMusicStudio'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_collections` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`toneIdsCsv` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        fun get(context: Context): SynthDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SynthDatabase::class.java,
                    "redstage_x_synth.db"
                ).addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
