package ca.directdemocracycanada.android.core.data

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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Entity(tableName = "api_cache_entries")
data class CacheEntryEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val cachedAtMillis: Long,
    val ttlMillis: Long,
    val source: String,
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM api_cache_entries WHERE cacheKey = :key LIMIT 1")
    suspend fun get(key: String): CacheEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: CacheEntryEntity)

    @Query("DELETE FROM api_cache_entries WHERE cacheKey = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM api_cache_entries WHERE cacheKey LIKE :prefix || '%'")
    suspend fun deleteByPrefix(prefix: String)

    @Query("DELETE FROM api_cache_entries")
    suspend fun clearAll()
}

@Database(
    entities = [CacheEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ApiCacheDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
}

/**
 * Room-backed L2 cache mirroring iOS APICacheStore with CacheFreshness stale-while-revalidate.
 */
@Singleton
class ApiCacheStore @Inject constructor(
    private val dao: CacheDao,
    private val json: Json,
) {
    suspend fun <T> get(
        key: String,
        serializer: KSerializer<T>,
        maxStaleMillis: Long = 24L * 60L * 60L * 1000L,
        nowMillis: Long = System.currentTimeMillis(),
    ): CachedValue<T>? {
        val entry = dao.get(key) ?: return null
        val freshness = CacheFreshness.classify(
            expiresAtMillis = entry.cachedAtMillis + entry.ttlMillis,
            nowMillis = nowMillis,
            maxStaleMillis = maxStaleMillis,
        )
        if (!freshness.canServe) {
            dao.delete(key)
            return null
        }
        val decoded = runCatching { json.decodeFromString(serializer, entry.payloadJson) }.getOrNull()
            ?: return null
        return CachedValue(decoded, freshness)
    }

    suspend fun <T> put(
        key: String,
        value: T,
        serializer: KSerializer<T>,
        ttlMillis: Long,
        source: String,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val encoded = runCatching { json.encodeToString(serializer, value) }.getOrNull() ?: return
        dao.upsert(
            CacheEntryEntity(
                cacheKey = key,
                payloadJson = encoded,
                cachedAtMillis = nowMillis,
                ttlMillis = ttlMillis,
                source = source,
            ),
        )
    }

    /**
     * Serve a saved copy while it is fresh (no network call: saves API usage), otherwise fetch and save.
     * If the fetch fails (offline, server down) an older copy up to [maxStaleMillis] old is served instead.
     */
    suspend fun <T> cachedOrFetch(
        key: String,
        serializer: KSerializer<T>,
        ttlMillis: Long,
        maxStaleMillis: Long = 7L * 24 * 60 * 60 * 1000,
        forceRefresh: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
        fetch: suspend () -> T,
    ): T {
        val saved = get(key, serializer, maxStaleMillis, nowMillis)
        if (!forceRefresh && saved?.freshness == CacheFreshness.FRESH) return saved.value
        val fresh = try {
            fetch()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return saved?.value ?: throw e
        }
        put(key, fresh, serializer, ttlMillis, source = key.substringBefore(':', key), nowMillis = nowMillis)
        return fresh
    }

    suspend fun delete(key: String) = dao.delete(key)
    suspend fun deleteByPrefix(prefix: String) = dao.deleteByPrefix(prefix)
    suspend fun clearAll() = dao.clearAll()
}

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun provideApiCacheDatabase(@ApplicationContext context: Context): ApiCacheDatabase =
        Room.databaseBuilder(context, ApiCacheDatabase::class.java, "dd_api_cache.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideCacheDao(db: ApiCacheDatabase): CacheDao = db.cacheDao()
}
