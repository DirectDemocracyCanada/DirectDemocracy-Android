package ca.directdemocracycanada.android.core.data

/**
 * Pure Kotlin port of iOS CacheFreshness.swift.
 * Supports stale-while-revalidate: views may paint [STALE] immediately
 * and refresh in the background; [TOO_OLD] is treated as a miss.
 */
enum class CacheFreshness {
    MISSING,
    FRESH,
    STALE,
    TOO_OLD;

    val canServe: Boolean
        get() = this == FRESH || this == STALE

    companion object {
        fun classify(
            expiresAtMillis: Long?,
            nowMillis: Long = System.currentTimeMillis(),
            maxStaleMillis: Long,
        ): CacheFreshness {
            if (expiresAtMillis == null) return MISSING
            // Saved while the phone clock was set ahead: don't trust it as fresh for months.
            if (expiresAtMillis - nowMillis > maxStaleMillis) return TOO_OLD
            if (expiresAtMillis >= nowMillis) return FRESH
            val agePastExpiry = nowMillis - expiresAtMillis
            return if (agePastExpiry <= maxStaleMillis) STALE else TOO_OLD
        }
    }
}

data class CachedValue<T>(
    val value: T,
    val freshness: CacheFreshness,
) {
    val isStale: Boolean get() = freshness == CacheFreshness.STALE
}
