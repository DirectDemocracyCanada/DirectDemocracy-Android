package ca.directdemocracycanada.android

/** An app screen that a website link (or a `directdemocracy://` link) opens. */
sealed interface AppLink {
    data object Home : AppLink
    data object Bills : AppLink
    data object Brief : AppLink
    data object Mps : AppLink
    data object Polls : AppLink
    data object Initiatives : AppLink
    data class Bill(val id: String, val session: String?) : AppLink
    data class Mp(val slug: String) : AppLink
    data class Map(val riding: String?) : AppLink
    data class Account(val tab: String) : AppLink
}

/**
 * Maps a website path to an app screen, or null for pages only the website has
 * (privacy, terms, claim, checkout...). Keep in step with the https intent-filter
 * paths in AndroidManifest.xml: a claimed path that returns null opens the app on
 * its current screen.
 */
fun parseAppLink(path: String, session: String? = null): AppLink? {
    val parts = path.split('/').filter { it.isNotBlank() }
    val first = parts.firstOrNull()?.lowercase()
    return when {
        first == null || (parts.size == 1 && first in setOf("home", "dashboard")) -> AppLink.Home
        first == "bills" -> when (parts.size) {
            1 -> AppLink.Bills
            2 -> AppLink.Bill(parts[1], session)
            else -> AppLink.Bill(parts[2], session ?: parts[1])
        }
        parts.size > 1 && first != "mp" && first != "district" && first != "profile" -> null
        first == "briefing" || first == "brief" -> AppLink.Brief
        first == "mp" -> if (parts.size == 2) AppLink.Mp(parts[1]) else null
        first in setOf("mp-score", "my-mp", "mps", "score") -> AppLink.Mps
        first == "polls" || first == "poll" -> AppLink.Polls
        first == "initiatives" -> AppLink.Initiatives
        first == "map" -> AppLink.Map(null)
        first == "district" -> if (parts.size == 2) AppLink.Map(parts[1]) else null
        first == "profile" || first == "account" -> AppLink.Account("progress")
        first == "settings" -> AppLink.Account("settings")
        else -> null
    }
}
