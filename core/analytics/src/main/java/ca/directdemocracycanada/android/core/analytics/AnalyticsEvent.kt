package ca.directdemocracycanada.android.core.analytics

import java.util.Locale

/**
 * All 48 frozen analytics event names ported verbatim from iOS Analytics.swift.
 * Shared contract across Web, iOS, and Android — NEVER rename or re-case.
 */
sealed class AnalyticsEvent(
    val name: String,
    val category: String,
    val properties: Map<String, String> = emptyMap(),
) {
    // Habit loop
    data class DailyActionViewed(val type: String) :
        AnalyticsEvent("daily_action_viewed", "habit", mapOf("type" to type))

    data class DailyActionStarted(val type: String) :
        AnalyticsEvent("daily_action_started", "habit", mapOf("type" to type))

    data class DailyActionCompleted(val type: String) :
        AnalyticsEvent("daily_action_completed", "habit", mapOf("type" to type))

    data class StreakSecured(val streak: Int) :
        AnalyticsEvent("streak_secured", "habit", mapOf("streak" to streak.toString()))

    data class ActionCompleteShown(val kind: String) :
        AnalyticsEvent("action_complete_shown", "habit", mapOf("kind" to kind))

    data class GuestActCompleted(val kind: String) :
        AnalyticsEvent("guest_act_completed", "habit", mapOf("kind" to kind))

    data class CivicPathStepCompleted(val step: String) :
        AnalyticsEvent("civic_path_step_completed", "habit", mapOf("step" to step))

    data class VoteCast(val choice: String) :
        AnalyticsEvent("vote_cast", "habit", mapOf("choice" to choice))

    data class PollAnswered(val choice: String) :
        AnalyticsEvent("poll_answered", "habit", mapOf("choice" to choice))

    // Home IA / navigation
    data object HomeAppeared : AnalyticsEvent("home_appeared", "navigation")

    data class HomePrimaryActVisible(val type: String) :
        AnalyticsEvent("home_primary_act_visible", "navigation", mapOf("type" to type))

    data class HomeFirstTap(val target: String) :
        AnalyticsEvent("home_first_tap", "navigation", mapOf("target" to target))

    // Session & performance
    data object SessionStarted : AnalyticsEvent("session_started", "session")

    data class TimeToFirstVote(val ms: Long, val kind: String) :
        AnalyticsEvent(
            "time_to_first_vote",
            "session",
            mapOf(
                "ms" to ms.toString(),
                "kind" to kind,
                "seconds" to String.format(Locale.US, "%.2f", ms / 1000.0),
            ),
        )

    data class MapFirstPaint(val ms: Long) :
        AnalyticsEvent("map_first_paint", "performance", mapOf("ms" to ms.toString()))

    data class MapOverlaysReady(val ms: Long) :
        AnalyticsEvent("map_overlays_ready", "performance", mapOf("ms" to ms.toString()))

    // Bills & content depth
    data class BillOpen(val billId: String, val source: String) :
        AnalyticsEvent("bill_open", "navigation", mapOf("bill_id" to billId, "source" to source))

    data class InterestSet(val count: Int) :
        AnalyticsEvent("interest_set", "content", mapOf("count" to count.toString()))

    data object ContinuityHit : AnalyticsEvent("continuity_hit", "content")
    data object ContinuityMiss : AnalyticsEvent("continuity_miss", "content")

    data class BillImpactViewed(val hasAverage: Boolean, val hasPersonal: Boolean) :
        AnalyticsEvent(
            "bill_impact_viewed",
            "content",
            mapOf(
                "has_average" to if (hasAverage) "1" else "0",
                "has_personal" to if (hasPersonal) "1" else "0",
            ),
        )

    data class BillImpactCta(val step: String) :
        AnalyticsEvent("bill_impact_cta", "content", mapOf("step" to step))

    data object BillDebateViewed : AnalyticsEvent("bill_debate_viewed", "content")

    data class BillDebateSideChanged(val side: String) :
        AnalyticsEvent("bill_debate_side_changed", "content", mapOf("side" to side))

    data class BillMpOpinionsViewed(val count: Int) :
        AnalyticsEvent("bill_mp_opinions_viewed", "content", mapOf("count" to count.toString()))

    data class BillMapOpened(val billId: String, val source: String) :
        AnalyticsEvent("bill_map_opened", "navigation", mapOf("bill_id" to billId, "source" to source))

    // Profile lesson-path funnel
    data class ProfileLessonStarted(val chapter: String) :
        AnalyticsEvent("profile_lesson_started", "onboarding", mapOf("chapter" to chapter))

    data class ProfileLessonStepViewed(val step: String) :
        AnalyticsEvent("profile_lesson_step_viewed", "onboarding", mapOf("step" to step))

    data class ProfileLessonStepCompleted(val step: String) :
        AnalyticsEvent("profile_lesson_step_completed", "onboarding", mapOf("step" to step))

    data class ProfileLessonSkipped(val chapter: String) :
        AnalyticsEvent("profile_lesson_skipped", "onboarding", mapOf("chapter" to chapter))

    data class ProfileLessonCompleted(val chapter: String) :
        AnalyticsEvent("profile_lesson_completed", "onboarding", mapOf("chapter" to chapter))

    data class ProfilePathNodeTapped(val node: String) :
        AnalyticsEvent("profile_path_node_tapped", "navigation", mapOf("node" to node))

    data class RecommendedAlreadyVotedShown(val billId: String, val surface: String) :
        AnalyticsEvent("recommended_already_voted_shown", "content", mapOf("bill_id" to billId, "surface" to surface))

    // Beaver walkthrough
    data object BeaverTourOffered : AnalyticsEvent("beaver_tour_offered", "onboarding")
    data object BeaverTourAccepted : AnalyticsEvent("beaver_tour_accepted", "onboarding")
    data object BeaverTourDeclined : AnalyticsEvent("beaver_tour_declined", "onboarding")
    data class BeaverTourStep(val step: String) :
        AnalyticsEvent("beaver_tour_step", "onboarding", mapOf("step" to step))

    data class BeaverTourSkipped(val step: String) :
        AnalyticsEvent("beaver_tour_skipped", "onboarding", mapOf("step" to step))

    data object BeaverTourCompleted : AnalyticsEvent("beaver_tour_completed", "onboarding")

    // Brief share
    data object BriefShareOpened : AnalyticsEvent("brief_share_opened", "share")
    data class BriefShareCompleted(val platform: String) :
        AnalyticsEvent("brief_share_completed", "share", mapOf("platform" to platform))

    // Breadcrumb layer
    data class ScreenViewed(val screen: String, val extra: Map<String, String> = emptyMap()) :
        AnalyticsEvent("screen_viewed", "navigation", extra + ("screen" to screen))

    data class ScreenExited(val screen: String, val ms: Long) :
        AnalyticsEvent("screen_exited", "navigation", mapOf("screen" to screen, "ms" to ms.toString()))

    data class TabSwitched(val to: String, val from: String, val source: String = "tab_bar") :
        AnalyticsEvent("tab_switched", "navigation", mapOf("to" to to, "from" to from, "source" to source))

    data class ElementTapped(val target: String, val screen: String, val detail: String? = null) :
        AnalyticsEvent(
            "element_tapped",
            "interaction",
            buildMap {
                put("target", target)
                put("screen", screen)
                if (detail != null) put("detail", detail)
            },
        )

    data class AppBackgrounded(val sessionMs: Long) :
        AnalyticsEvent("app_backgrounded", "session", mapOf("ms" to sessionMs.toString()))

    // Data integrity
    data class DataIntegrityConcern(val surface: String, val billId: String, val detail: String) :
        AnalyticsEvent(
            "data_integrity_concern",
            "integrity",
            mapOf("surface" to surface, "bill_id" to billId, "detail" to detail),
        )

    data class SummaryUnavailable(val surface: String, val billId: String, val reason: String) :
        AnalyticsEvent(
            "summary_unavailable",
            "integrity",
            mapOf("surface" to surface, "bill_id" to billId, "reason" to reason),
        )
}
