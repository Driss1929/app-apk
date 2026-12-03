package com.aistudio.i2universe.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "universe_snapshot")
data class UniverseSnapshotEntity(
    @PrimaryKey val id: Int = 1,
    val stateJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "activity_audit")
data class ActivityAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actor: String,
    val category: String,
    val summary: String,
    val createdAtMillis: Long
)

@Dao
interface UniverseDao {
    @Query("SELECT * FROM universe_snapshot WHERE id = 1")
    fun observeSnapshot(): Flow<UniverseSnapshotEntity?>

    @Query("SELECT * FROM universe_snapshot WHERE id = 1")
    suspend fun getSnapshot(): UniverseSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(entity: UniverseSnapshotEntity)

    @Insert
    suspend fun insertAudit(entry: ActivityAuditEntity)
}

@Database(
    entities = [UniverseSnapshotEntity::class, ActivityAuditEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun universeDao(): UniverseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "i2_universe.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
