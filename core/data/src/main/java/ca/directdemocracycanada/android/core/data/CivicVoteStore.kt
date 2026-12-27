package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.model.UserVoteRecord
import ca.directdemocracycanada.android.core.model.VoteChoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single client-side vote spine mirroring iOS CivicVoteStore.
 * Source of truth is always the production PostgreSQL ledger via GET /votes/history
 * and POST /votes, backed by user-scoped L2 Room cache for instant cold-start state.
 * Purged completely on sign-out to prevent cross-account leakage.
 */
@Singleton
class CivicVoteStore {
    private val apiCacheStore: ApiCacheStore?

    @Inject
    constructor(apiCacheStore: ApiCacheStore) {
        this.apiCacheStore = apiCacheStore
    }

    /** Test-only constructor without Room L2 cache. */
    constructor() {
        this.apiCacheStore = null
    }

    private val _records = MutableStateFlow<List<UserVoteRecord>>(emptyList())
    val records: StateFlow<List<UserVoteRecord>> = _records.asStateFlow()

    private val _choicesByKey = MutableStateFlow<Map<String, VoteChoice>>(emptyMap())
    val choicesByKey: StateFlow<Map<String, VoteChoice>> = _choicesByKey.asStateFlow()

    private var activeUserId: String? = null

    suspend fun hydrateFromCache(userId: String) {
        activeUserId = userId
        val cache = apiCacheStore ?: return
        val cached = cache.get(
            key = cacheKey(userId),
            serializer = ListSerializer(UserVoteRecord.serializer()),
            maxStaleMillis = VOTE_CACHE_MAX_STALE_MS,
        )
        if (cached != null && _records.value.isEmpty()) {
            replaceFromHistory(cached.value)
        }
    }

    suspend fun replaceAndPersist(userId: String, history: List<UserVoteRecord>) {
        activeUserId = userId
        replaceFromHistory(history)
        apiCacheStore?.put(
            key = cacheKey(userId),
            value = history,
            serializer = ListSerializer(UserVoteRecord.serializer()),
            ttlMillis = VOTE_CACHE_TTL_MS,
            source = "votes/history",
        )
    }

    fun replaceFromHistory(history: List<UserVoteRecord>) {
        _records.value = history
        val map = mutableMapOf<String, VoteChoice>()
        for (record in history) {
            val choice = VoteChoice.fromRaw(record.choice) ?: continue
            indexKeys(record.billId, record.externalBillId).forEach { key ->
                map[key] = choice
            }
        }
        _choicesByKey.value = map
    }

    fun markLocalVote(
        billId: String,
        externalBillId: String?,
        choice: VoteChoice,
        title: String? = null,
        parliamentSession: String? = null,
    ) {
        val updated = _choicesByKey.value.toMutableMap()
        indexKeys(billId, externalBillId).forEach { key ->
            updated[key] = choice
        }
        _choicesByKey.value = updated

        val existing = _records.value.filterNot { rec ->
            val keys = indexKeys(rec.billId, rec.externalBillId)
            indexKeys(billId, externalBillId).any { it in keys }
        }
        val synthetic = UserVoteRecord(
            id = "local-$billId",
            billId = billId,
            choice = choice.apiValue,
            billTitle = title,
            externalBillId = externalBillId,
            parliamentSession = parliamentSession,
        )
        _records.value = listOf(synthetic) + existing
    }

    suspend fun persistCurrentVotes() {
        val userId = activeUserId ?: return
        apiCacheStore?.put(
            key = cacheKey(userId),
            value = _records.value,
            serializer = ListSerializer(UserVoteRecord.serializer()),
            ttlMillis = VOTE_CACHE_TTL_MS,
            source = "votes/history",
        )
    }

    fun choiceFor(vararg aliases: String?): VoteChoice? {
        val current = _choicesByKey.value
        for (alias in aliases) {
            val key = normalizeKey(alias) ?: continue
            current[key]?.let { return it }
        }
        return null
    }

    fun hasVoted(vararg aliases: String?): Boolean = choiceFor(*aliases) != null

    fun clear() {
        activeUserId = null
        _records.value = emptyList()
        _choicesByKey.value = emptyMap()
    }

    suspend fun clearPersistedCache() {
        clear()
        apiCacheStore?.deleteByPrefix(CACHE_KEY_PREFIX)
    }

    private fun indexKeys(vararg raw: String?): Set<String> =
        raw.mapNotNull { normalizeKey(it) }.toSet()

    private fun normalizeKey(raw: String?): String? =
        raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

    private fun cacheKey(userId: String): String = "$CACHE_KEY_PREFIX$userId"

    companion object {
        private const val CACHE_KEY_PREFIX = "user:votes:"
        private const val VOTE_CACHE_TTL_MS = 10L * 60L * 1000L
        private const val VOTE_CACHE_MAX_STALE_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
