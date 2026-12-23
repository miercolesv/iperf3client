package com.coding.iperf3client.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.coding.iperf3client.iperf.IntervalSample
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.iperf.TestSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

@Database(entities = [SavedServer::class, TestResult::class], version = 1)
@TypeConverters(JsonConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun servers(): ServerDao
    abstract fun results(): ResultDao

    companion object {
        fun open(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "iperf3.db").build()
    }
}

@Dao
interface ServerDao {
    @Query("SELECT * FROM servers ORDER BY isFavorite DESC, name COLLATE NOCASE")
    fun observeAll(): Flow<List<SavedServer>>

    @Upsert
    suspend fun save(server: SavedServer)

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ResultDao {
    @Query("SELECT * FROM test_results ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<TestResult>>

    @Query("SELECT * FROM test_results WHERE id = :id")
    fun observe(id: Long): Flow<TestResult?>

    /** @return the id of a new row, or -1 when [result] replaced an existing one. */
    @Upsert
    suspend fun save(result: TestResult): Long

    @Query("DELETE FROM test_results WHERE id = :id")
    suspend fun delete(id: Long)
}

/** Stores the parts of a result that are only ever read as a whole. */
class JsonConverters {
    private val json = Json {
        ignoreUnknownKeys = true
        // What is stored must not change its meaning when a default does
        encodeDefaults = true
    }

    @TypeConverter
    fun configToJson(value: TestConfig): String = json.encodeToString(value)

    @TypeConverter
    fun configFromJson(value: String): TestConfig = json.decodeFromString(value)

    @TypeConverter
    fun summaryToJson(value: TestSummary): String = json.encodeToString(value)

    @TypeConverter
    fun summaryFromJson(value: String): TestSummary = json.decodeFromString(value)

    @TypeConverter
    fun samplesToJson(value: List<IntervalSample>): String = json.encodeToString(value)

    @TypeConverter
    fun samplesFromJson(value: String): List<IntervalSample> = json.decodeFromString(value)
}
