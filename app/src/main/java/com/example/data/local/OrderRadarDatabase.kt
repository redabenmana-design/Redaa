package com.example.data.local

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
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "rule_profiles")
data class RuleProfileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val minPayout: Double,
  val autoAcceptEnabled: Boolean,
  val autoAcceptDelaySec: Float,
  val allowedPlatformsCsv: String,
  val allowedOriginCitiesCsv: String,
  val allowedDestCitiesCsv: String,
  val blockedKeywordsCsv: String,
  val boostedKeywordsCsv: String,
  val isActive: Boolean,
)

@Entity(tableName = "order_records")
data class OrderRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val platform: String,
  val payout: Double,
  val fromCity: String,
  val toCity: String,
  val rawText: String,
  val source: String,
  val status: String,
  val profileName: String,
  val score: Int,
  val summaryReason: String,
  val checksSerialized: String,
  val createdAtMillis: Long,
)

@Dao
interface RuleProfileDao {
  @Query("SELECT * FROM rule_profiles ORDER BY id ASC")
  fun observeProfiles(): Flow<List<RuleProfileEntity>>

  @Query("SELECT COUNT(*) FROM rule_profiles")
  suspend fun countProfiles(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: RuleProfileEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<RuleProfileEntity>)

  @Update
  suspend fun update(entity: RuleProfileEntity)

  @Query("UPDATE rule_profiles SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
  suspend fun setActiveProfile(activeId: Long)

  @Query("DELETE FROM rule_profiles WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM rule_profiles")
  suspend fun clearAll()
}

@Dao
interface OrderRecordDao {
  @Query("SELECT * FROM order_records ORDER BY createdAtMillis DESC")
  fun observeOrders(): Flow<List<OrderRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: OrderRecordEntity): Long

  @Query("DELETE FROM order_records WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM order_records")
  suspend fun clearAll()
}

@Database(
  entities = [RuleProfileEntity::class, OrderRecordEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class OrderRadarDatabase : RoomDatabase() {
  abstract fun ruleProfileDao(): RuleProfileDao
  abstract fun orderRecordDao(): OrderRecordDao

  companion object {
    @Volatile private var INSTANCE: OrderRadarDatabase? = null

    fun getInstance(context: Context): OrderRadarDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                OrderRadarDatabase::class.java,
                "order_radar.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
  }
}
