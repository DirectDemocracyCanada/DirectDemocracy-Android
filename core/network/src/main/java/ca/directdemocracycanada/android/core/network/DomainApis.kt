package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.model.AfterVoteSummary
import ca.directdemocracycanada.android.core.model.ApiBill
import ca.directdemocracycanada.android.core.model.ApiInitiative
import ca.directdemocracycanada.android.core.model.ApiMp
import ca.directdemocracycanada.android.core.model.ApiNotification
import ca.directdemocracycanada.android.core.model.ApiResponse
import ca.directdemocracycanada.android.core.model.AuthMeResponseData
import ca.directdemocracycanada.android.core.model.AuthResponseData
import ca.directdemocracycanada.android.core.model.BetaFeedbackBody
import ca.directdemocracycanada.android.core.model.BillDeepDiveResponseData
import ca.directdemocracycanada.android.core.model.BillDetailWrapper
import ca.directdemocracycanada.android.core.model.BillSentimentPayload
import ca.directdemocracycanada.android.core.model.BillSessionsData
import ca.directdemocracycanada.android.core.model.BillsListData
import ca.directdemocracycanada.android.core.model.BriefingArchiveItem
import ca.directdemocracycanada.android.core.model.BriefingFeedbackBody
import ca.directdemocracycanada.android.core.model.BriefingFeedbackData
import ca.directdemocracycanada.android.core.model.ChangePasswordBody
import ca.directdemocracycanada.android.core.model.DailyActionEnvelopeData
import ca.directdemocracycanada.android.core.model.DailyBriefingData
import ca.directdemocracycanada.android.core.model.DistrictMapDataEntry
import ca.directdemocracycanada.android.core.model.FinanceSnapshotData
import ca.directdemocracycanada.android.core.model.FiscalAiAnalysis
import ca.directdemocracycanada.android.core.model.FollowedBillIdsResponse
import ca.directdemocracycanada.android.core.model.GlobalSearchResults
import ca.directdemocracycanada.android.core.model.IndicatorSeriesData
import ca.directdemocracycanada.android.core.model.IndicatorSnapshot
import ca.directdemocracycanada.android.core.model.InitiativeSubmitBody
import ca.directdemocracycanada.android.core.model.InitiativeVoteBody
import ca.directdemocracycanada.android.core.model.InitiativesListData
import ca.directdemocracycanada.android.core.model.IntelDigest
import ca.directdemocracycanada.android.core.model.LoginDataPayload
import ca.directdemocracycanada.android.core.model.LoginRequest
import ca.directdemocracycanada.android.core.model.MfaVerifyRequest
import ca.directdemocracycanada.android.core.model.MpBillOpinionsData
import ca.directdemocracycanada.android.core.model.MpBillVote
import ca.directdemocracycanada.android.core.model.MpClaimInitiateBody
import ca.directdemocracycanada.android.core.model.MpClaimInitiateResponse
import ca.directdemocracycanada.android.core.model.MpCreateNoticeBody
import ca.directdemocracycanada.android.core.model.MpCreateQuestionBody
import ca.directdemocracycanada.android.core.model.MpInboxResponse
import ca.directdemocracycanada.android.core.model.MpListResponse
import ca.directdemocracycanada.android.core.model.MpNotice
import ca.directdemocracycanada.android.core.model.MpNoticeListResponse
import ca.directdemocracycanada.android.core.model.MpOpenLedger
import ca.directdemocracycanada.android.core.model.MpPlatformData
import ca.directdemocracycanada.android.core.model.MpQuestion
import ca.directdemocracycanada.android.core.model.MpQuestionListResponse
import ca.directdemocracycanada.android.core.model.MpSignupConfirmBody
import ca.directdemocracycanada.android.core.model.MpSignupResendBody
import ca.directdemocracycanada.android.core.model.PasswordChangedData
import ca.directdemocracycanada.android.core.model.PasswordResetCompleteBody
import ca.directdemocracycanada.android.core.model.PasswordResetRequestBody
import ca.directdemocracycanada.android.core.model.PasswordResetVerifyBody
import ca.directdemocracycanada.android.core.model.PersonalSummaryData
import ca.directdemocracycanada.android.core.model.PersonalSummaryRequest
import ca.directdemocracycanada.android.core.model.PoliticalSignal
import ca.directdemocracycanada.android.core.model.PollHistoryEntry
import ca.directdemocracycanada.android.core.model.PollMapDataEnvelope
import ca.directdemocracycanada.android.core.model.PollSubmitRequest
import ca.directdemocracycanada.android.core.model.PollTopicVoteResponseData
import ca.directdemocracycanada.android.core.model.PollTopicVoteSubmitRequest
import ca.directdemocracycanada.android.core.model.PollTopicsListEnvelope
import ca.directdemocracycanada.android.core.model.PostBillVoteBody
import ca.directdemocracycanada.android.core.model.PostalCodeLookupData
import ca.directdemocracycanada.android.core.model.PremiumUpgradeBody
import ca.directdemocracycanada.android.core.model.RegisterRequest
import ca.directdemocracycanada.android.core.model.RegisterResponseData
import ca.directdemocracycanada.android.core.model.SankeyBudgetFlow
import ca.directdemocracycanada.android.core.model.SmsVerifyConfirmBody
import ca.directdemocracycanada.android.core.model.SmsVerifySendBody
import ca.directdemocracycanada.android.core.model.StreakPayload
import ca.directdemocracycanada.android.core.model.TopicsHeatmapResponse
import ca.directdemocracycanada.android.core.model.TrendAnalysis
import ca.directdemocracycanada.android.core.model.UnreadNotificationCountData
import ca.directdemocracycanada.android.core.model.UpcomingVotesData
import ca.directdemocracycanada.android.core.model.UpdateDistrictBody
import ca.directdemocracycanada.android.core.model.UpdateInterestsBody
import ca.directdemocracycanada.android.core.model.NotificationPrefsData
import ca.directdemocracycanada.android.core.model.UpdateNotificationPrefsBody
import ca.directdemocracycanada.android.core.model.UpdateProfileBody
import ca.directdemocracycanada.android.core.model.UpdateTimezoneBody
import ca.directdemocracycanada.android.core.model.DebateXpBody
import ca.directdemocracycanada.android.core.model.DebateXpResult
import ca.directdemocracycanada.android.core.model.XpSummary
import ca.directdemocracycanada.android.core.model.UserStats
import ca.directdemocracycanada.android.core.model.UserVoteRecord
import kotlinx.serialization.Serializable
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<LoginDataPayload>

    @POST("auth/mfa/verify")
    suspend fun verifyMfa(@Body body: MfaVerifyRequest): ApiResponse<AuthResponseData>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<RegisterResponseData>

    @POST("auth/register/mp-confirm")
    suspend fun confirmMpSignup(@Body body: MpSignupConfirmBody): ApiResponse<AuthResponseData>

    @POST("auth/register/mp-resend")
    suspend fun resendMpSignup(@Body body: MpSignupResendBody): Response<ResponseBody>

    @GET("auth/me")
    suspend fun me(): ApiResponse<AuthMeResponseData>

    @POST("auth/password/reset/request")
    suspend fun requestPasswordReset(@Body body: PasswordResetRequestBody): Response<ResponseBody>

    @POST("auth/password/reset/verify")
    suspend fun verifyPasswordReset(@Body body: PasswordResetVerifyBody): Response<ResponseBody>

    @POST("auth/password/reset")
    suspend fun completePasswordReset(@Body body: PasswordResetCompleteBody): Response<ResponseBody>

    @POST("auth/change-password")
    suspend fun changePassword(@Body body: ChangePasswordBody): Response<ApiResponse<PasswordChangedData>>

    @POST("auth/verify/sms/send")
    suspend fun sendSmsVerification(@Body body: SmsVerifySendBody): Response<ResponseBody>

    @POST("auth/verify/sms/confirm")
    suspend fun confirmSmsVerification(@Body body: SmsVerifyConfirmBody): Response<ResponseBody>
}

interface BillsApi {
    @GET("bills")
    suspend fun fetchBills(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 25,
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("type") type: String? = null,
        @Query("category") category: String? = null,
        @Query("parliamentSession") parliamentSession: String? = null,
        @Query("jurisdiction") jurisdiction: String? = null,
    ): ApiResponse<BillsListData>

    @GET("bills/sessions")
    suspend fun fetchBillSessions(
        @Query("jurisdiction") jurisdiction: String = "federal",
    ): ApiResponse<BillSessionsData>

    @GET("bills/trending")
    suspend fun fetchTrendingBills(
        @Query("limit") limit: Int = 6,
    ): ApiResponse<List<ApiBill>>

    @GET("votes/bill/{externalBillId}")
    suspend fun fetchBillDetail(
        @Path("externalBillId") externalBillId: String,
        @Query("parliamentSession") parliamentSession: String? = null,
    ): ApiResponse<BillDetailWrapper>

    @GET("bills/{billId}/deep-dive")
    suspend fun fetchBillDeepDive(
        @Path("billId") billId: String,
    ): ApiResponse<BillDeepDiveResponseData>

    @GET("api/bills/{billId}/mp-opinions")
    suspend fun fetchMpBillOpinions(
        @Path("billId") billId: String,
        @Query("parliamentSession") parliamentSession: String? = null,
    ): ApiResponse<MpBillOpinionsData>

    @POST("bills/{id}/follow")
    suspend fun followBill(@Path("id") billId: String): Response<ResponseBody>

    @DELETE("bills/{id}/follow")
    suspend fun unfollowBill(@Path("id") billId: String): Response<ResponseBody>

    @GET("bills/followed/ids")
    suspend fun fetchFollowedBillIds(): FollowedBillIdsResponse

    @POST("api/ai/personal-summary/{billId}")
    suspend fun fetchPersonalSummary(
        @Path("billId") billId: String,
        @Body body: PersonalSummaryRequest,
    ): ApiResponse<PersonalSummaryData>
}

interface VotesApi {
    @GET("votes/upcoming")
    suspend fun fetchUpcomingVotes(
        @Query("jurisdiction") jurisdiction: String? = null,
    ): ApiResponse<UpcomingVotesData>

    @GET("votes/history")
    suspend fun fetchVoteHistory(): ApiResponse<List<UserVoteRecord>>

    @GET("votes/export/csv")
    suspend fun exportVoteHistoryCsv(): Response<ResponseBody>

    @GET("votes/bill/{id}/after-vote")
    suspend fun fetchAfterVote(@Path("id") billId: String): ApiResponse<AfterVoteSummary>

    @POST("votes/bill/{id}/mp-alert")
    suspend fun enableMpAlert(@Path("id") billId: String): Response<ResponseBody>

    @DELETE("votes/bill/{id}/mp-alert")
    suspend fun disableMpAlert(@Path("id") billId: String): Response<ResponseBody>

    /**
     * Returns raw Response<ResponseBody> so a 2xx commit never fails on envelope decoding.
     * Paired with SafeRetryInterceptor (never retries POST).
     */
    @POST("votes")
    suspend fun submitVote(@Body body: PostBillVoteBody): Response<ResponseBody>
}

interface UserCivicApi {
    @GET("user/me/streak")
    suspend fun fetchStreak(): ApiResponse<StreakPayload>

    @PATCH("user/me/timezone")
    suspend fun updateTimezone(@Body body: UpdateTimezoneBody): Response<ResponseBody>

    @GET("user/me/daily-action")
    suspend fun fetchDailyAction(): ApiResponse<DailyActionEnvelopeData>

    @GET("user/me/xp")
    suspend fun fetchXp(): ApiResponse<XpSummary>

    @POST("user/me/xp/debate")
    suspend fun sendDebateXp(@Body body: DebateXpBody): ApiResponse<DebateXpResult>

    @GET("user/stats")
    suspend fun fetchUserStats(): ApiResponse<UserStats>

    @GET("districts/lookup/{postcode}")
    suspend fun lookupDistrictByPostcode(
        @Path("postcode") postcode: String,
    ): ApiResponse<PostalCodeLookupData>

    @GET("notifications")
    suspend fun fetchNotifications(): ApiResponse<List<ApiNotification>>

    @GET("notifications/preferences")
    suspend fun fetchNotificationPrefs(): ApiResponse<NotificationPrefsData>

    @GET("notifications/unread-count")
    suspend fun fetchUnreadNotificationCount(): ApiResponse<UnreadNotificationCountData>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): Response<ResponseBody>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ResponseBody>

    @PATCH("user/profile")
    suspend fun updateProfile(@Body body: UpdateProfileBody): Response<ResponseBody>

    @PATCH("user/district")
    suspend fun updateDistrict(@Body body: UpdateDistrictBody): Response<ResponseBody>

    @PATCH("user/preferences")
    suspend fun updateInterests(@Body body: UpdateInterestsBody): Response<ResponseBody>

    @PATCH("user/preferences")
    suspend fun updateNotificationPrefs(@Body body: UpdateNotificationPrefsBody): Response<ResponseBody>

    @POST("user/upgrade")
    suspend fun activateFreeBetaPro(@Body body: PremiumUpgradeBody): Response<ResponseBody>

    @DELETE("user/account")
    suspend fun deleteAccount(): Response<ResponseBody>

    @DELETE("api/ai/personal-summary")
    suspend fun deletePersonalAiSummaries(): Response<ResponseBody>

    @POST("feedback")
    suspend fun submitBetaFeedback(@Body body: BetaFeedbackBody): Response<ResponseBody>
}

interface PollsApi {
    @GET("polls/topics")
    suspend fun fetchPollTopics(): ApiResponse<PollTopicsListEnvelope>

    @POST("polls/topics/{id}/vote")
    suspend fun submitPollTopicVote(
        @Path("id") topicId: String,
        @Body body: PollTopicVoteSubmitRequest,
    ): ApiResponse<PollTopicVoteResponseData>

    @GET("polls/history")
    suspend fun fetchPollHistory(): ApiResponse<Map<String, PollHistoryEntry>>

    @POST("polls/submit")
    suspend fun submitIssueRatings(@Body body: PollSubmitRequest): Response<ResponseBody>

    @GET("polls/map-data")
    suspend fun fetchPollMapData(@Query("issue") issue: String): PollMapDataEnvelope

    @GET("initiatives")
    suspend fun fetchInitiatives(): ApiResponse<InitiativesListData>

    @POST("initiatives")
    suspend fun createInitiative(@Body body: InitiativeSubmitBody): Response<ResponseBody>

    @POST("initiatives/{id}/vote")
    suspend fun voteInitiative(
        @Path("id") id: String,
        @Body body: InitiativeVoteBody,
    ): Response<ResponseBody>

    @GET("search")
    suspend fun globalSearch(@Query("q") query: String): ApiResponse<GlobalSearchResults>

    @GET("districts/map-data")
    suspend fun fetchDistrictsMapData(): ApiResponse<Map<String, DistrictMapDataEntry>>

    @GET("bills/{id}/sentiment")
    suspend fun fetchBillSentimentMap(@Path("id") billId: String): ApiResponse<BillSentimentPayload>
}

interface BriefingApi {
    @GET("briefing/today")
    suspend fun fetchBriefingToday(): ApiResponse<DailyBriefingData>

    @GET("briefing/personal")
    suspend fun fetchBriefingPersonal(): ApiResponse<DailyBriefingData>

    @GET("briefing/intel")
    suspend fun fetchIntelDigest(): ApiResponse<IntelDigest>

    @GET("briefing/intel/archive")
    suspend fun fetchBriefingArchive(
        @Query("limit") limit: Int = 20,
    ): ApiResponse<List<BriefingArchiveItem>>

    @GET("briefing/intel/{date}")
    suspend fun fetchBriefingByDate(@Path("date") date: String): ApiResponse<IntelDigest>

    @GET("briefing/feedback")
    suspend fun fetchBriefingFeedback(@Query("type") type: String = "daily"): ApiResponse<BriefingFeedbackData>

    @POST("briefing/feedback")
    suspend fun submitBriefingFeedback(@Body body: BriefingFeedbackBody): ApiResponse<BriefingFeedbackData>

    // Trends & Economic Indicators
    @GET("trends/indicators/snapshot")
    suspend fun fetchIndicatorsSnapshot(): ApiResponse<List<IndicatorSnapshot>>

    @GET("trends/indicators/{key}")
    suspend fun fetchIndicatorSeries(
        @Path("key") key: String,
        @Query("days") days: Int = 90,
    ): ApiResponse<IndicatorSeriesData>

    @GET("trends/signals/today")
    suspend fun fetchTodaySignal(): ApiResponse<PoliticalSignal>

    @GET("trends/topics")
    suspend fun fetchTopicHeatmap(@Query("days") days: Int = 14): ApiResponse<TopicsHeatmapResponse>

    @GET("trends/analysis")
    suspend fun fetchLatestTrendAnalysis(): ApiResponse<TrendAnalysis>

    // Federal Finances & Fiscal AI Analysis
    @GET("insights/government-finance")
    suspend fun fetchFederalFinanceSnapshot(): ApiResponse<FinanceSnapshotData>

    @GET("insights/budget-flow")
    suspend fun fetchFederalBudgetFlow(): ApiResponse<SankeyBudgetFlow>

    @GET("insights/ai-analysis")
    suspend fun fetchFiscalAiAnalysis(): ApiResponse<FiscalAiAnalysis>
}

interface MpApi {
    @GET("api/mp")
    suspend fun fetchMps(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("search") search: String? = null,
        @Query("province") province: String? = null,
        @Query("party") party: String? = null,
        @Query("district") district: String? = null,
    ): ApiResponse<MpListResponse>

    @GET("api/mp/profile/{slug}")
    suspend fun fetchMpProfile(@Path("slug") slug: String): ApiResponse<ApiMp>

    @GET("api/mp/profile/{slug}/votes")
    suspend fun fetchMpVotes(@Path("slug") slug: String): ApiResponse<List<MpBillVote>>

    @GET("api/mp/profile/{slug}/platform")
    suspend fun fetchMpPlatform(@Path("slug") slug: String): ApiResponse<MpPlatformData>

    @GET("api/mp/{mpId}/ledger")
    suspend fun fetchMpOpenLedger(@Path("mpId") mpId: String): ApiResponse<MpOpenLedger>

    @GET("api/mp/profile/{slug}/questions")
    suspend fun fetchMpQuestions(
        @Path("slug") slug: String,
        @Query("sort") sort: String = "new",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<MpQuestionListResponse>

    @POST("api/mp/profile/{slug}/questions")
    suspend fun createMpQuestion(
        @Path("slug") slug: String,
        @Body body: MpCreateQuestionBody,
    ): ApiResponse<MpQuestion>

    @POST("api/mp/questions/{id}/upvote")
    suspend fun upvoteMpQuestion(@Path("id") id: String): Response<ResponseBody>

    @GET("api/mp/profile/{slug}/notices")
    suspend fun fetchMpNotices(
        @Path("slug") slug: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<MpNoticeListResponse>

    @POST("api/mp/profile/{slug}/claim")
    suspend fun initiateMpClaim(
        @Path("slug") slug: String,
        @Body body: MpClaimInitiateBody,
    ): ApiResponse<MpClaimInitiateResponse>

    @GET("api/me/mp-inbox")
    suspend fun fetchMpInbox(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<MpInboxResponse>

    @POST("api/me/mp/notices")
    suspend fun createMpNotice(@Body body: MpCreateNoticeBody): ApiResponse<MpNotice>
}

@Serializable
data class AnalyticsEventBody(
    val name: String,
    val category: String,
    val sessionId: String,
    val properties: Map<String, String> = emptyMap(),
    val client: String = "android",
)

@Serializable
data class AnalyticsBatchBody(
    val events: List<AnalyticsEventBody>,
)

interface AnalyticsApi {
    @POST("analytics/events")
    suspend fun sendEvents(@Body body: AnalyticsBatchBody): Response<ResponseBody>
}
