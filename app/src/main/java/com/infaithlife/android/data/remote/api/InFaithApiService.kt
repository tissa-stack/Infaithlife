package com.infaithlife.android.data.remote.api

import com.infaithlife.android.data.remote.dto.AlarmEventRequestDto
import com.infaithlife.android.data.remote.dto.AlarmEventResponseDto
import com.infaithlife.android.data.remote.dto.DailyVerseDto
import com.infaithlife.android.data.remote.dto.EngagementActionResponseDto
import com.infaithlife.android.data.remote.dto.EngagementShareRequestDto
import com.infaithlife.android.data.remote.dto.EngagementViewRequestDto
import com.infaithlife.android.data.remote.dto.FaqItemDto
import com.infaithlife.android.data.remote.dto.GuestTokenResponse
import com.infaithlife.android.data.remote.dto.IapTransactionRequestDto
import com.infaithlife.android.data.remote.dto.InterestCatalogEntryDto
import com.infaithlife.android.data.remote.dto.MeIapResponseDto
import com.infaithlife.android.data.remote.dto.LogoutRequest
import com.infaithlife.android.data.remote.dto.LogoutResponse
import com.infaithlife.android.data.remote.dto.OauthLoginRequest
import com.infaithlife.android.data.remote.dto.OauthLoginResponse
import com.infaithlife.android.data.remote.dto.UploadPresignRequestDto
import com.infaithlife.android.data.remote.dto.UploadPresignResponseDto
import com.infaithlife.android.data.remote.dto.UserActivityResponseDto
import com.infaithlife.android.data.remote.dto.UpdateMyProfileRequestDto
import com.infaithlife.android.data.remote.dto.UpdateMyPreferencesRequestDto
import com.infaithlife.android.data.remote.dto.UserInterestDto
import com.infaithlife.android.data.remote.dto.UserInterestsRequestDto
import com.infaithlife.android.data.remote.dto.UserPreferencesDto
import com.infaithlife.android.data.remote.dto.UserProfileResponseDto
import com.infaithlife.android.data.remote.dto.NotificationDto
import com.infaithlife.android.data.remote.dto.NotificationPatchResponseDto
import com.infaithlife.android.data.remote.dto.NotificationsListResponseDto
import com.infaithlife.android.data.remote.dto.UnreadNotificationCountDto
import com.infaithlife.android.data.remote.dto.RegisterDeviceRequest
import com.infaithlife.android.data.remote.dto.RegisterDeviceResponse
import com.infaithlife.android.data.remote.dto.SupportTicketCreateRequestDto
import com.infaithlife.android.data.remote.dto.SupportTicketResponseDto
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit service for the stage API base URL.
 */
interface InFaithApiService {

    @POST("api/v1/auth/oauth")
    suspend fun oauthLogin(@Body body: OauthLoginRequest): OauthLoginResponse

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body body: LogoutRequest): LogoutResponse

    @POST("api/v1/auth/guest")
    suspend fun guestToken(): GuestTokenResponse

    @GET("api/v1/content/interests/catalog")
    suspend fun getInterestCatalog(): List<InterestCatalogEntryDto>

    @GET("api/v1/content/faqs")
    suspend fun getFaqs(@Query("category") category: String? = null): List<FaqItemDto>

    @GET("api/v1/content/legal/privacy-policy")
    suspend fun getPrivacyPolicy(): ResponseBody

    @GET("api/v1/content/legal/terms-of-service")
    suspend fun getTermsOfService(): ResponseBody

    @GET("api/v1/content/legal/licenses")
    suspend fun getLicenses(): ResponseBody

    @GET("api/v1/users/me/interests")
    suspend fun getMyInterests(): List<UserInterestDto>

    @PUT("api/v1/users/me/interests")
    suspend fun setMyInterests(@Body body: UserInterestsRequestDto): List<UserInterestDto>

    @GET("api/v1/users/me/activity")
    suspend fun getMyActivity(): UserActivityResponseDto

    @GET("api/v1/users/me")
    suspend fun getMyProfile(): UserProfileResponseDto

    @GET("api/v1/me/iap")
    suspend fun getMeIap(): MeIapResponseDto

    @POST("api/v1/iap/transaction")
    suspend fun postIapTransaction(@Body body: IapTransactionRequestDto): okhttp3.ResponseBody

    @PUT("api/v1/users/me")
    suspend fun updateMyProfile(@Body body: UpdateMyProfileRequestDto): UserProfileResponseDto

    @DELETE("api/v1/users/me")
    suspend fun deleteMyAccount(): ResponseBody

    @GET("api/v1/users/me/preferences")
    suspend fun getMyPreferences(): UserPreferencesDto

    @PUT("api/v1/users/me/preferences")
    suspend fun updateMyPreferences(@Body body: UpdateMyPreferencesRequestDto): UserPreferencesDto

    @POST("api/v1/uploads/presign")
    suspend fun presignUpload(@Body body: UploadPresignRequestDto): UploadPresignResponseDto

    @POST("api/v1/support/tickets")
    suspend fun createSupportTicket(@Body body: SupportTicketCreateRequestDto): SupportTicketResponseDto

    @GET("api/v1/uploads/purposes")
    suspend fun listUploadPurposes(): Map<String, Any>

    @GET("api/v1/daily-verses/today")
    suspend fun getTodayDailyVerse(@Query("lang") lang: String): DailyVerseDto

    @POST("api/v1/alarms/events")
    suspend fun postAlarmEvent(@Body body: AlarmEventRequestDto): AlarmEventResponseDto

    @POST("api/v1/engagement/view")
    suspend fun postEngagementView(@Body body: EngagementViewRequestDto): EngagementActionResponseDto

    @POST("api/v1/engagement/share")
    suspend fun postEngagementShare(@Body body: EngagementShareRequestDto): EngagementActionResponseDto

    @GET("api/v1/notifications")
    suspend fun listNotifications(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): NotificationsListResponseDto

    @PATCH("api/v1/notifications/{notification_id}/read")
    suspend fun markNotificationRead(
        @Path("notification_id") notificationId: String,
    ): NotificationPatchResponseDto

    @PATCH("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(): NotificationPatchResponseDto

    @GET("api/v1/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): UnreadNotificationCountDto

    @GET("api/v1/notifications/{notification_id}")
    suspend fun getNotification(
        @Path("notification_id") notificationId: String,
    ): NotificationDto

    @POST("api/v1/users/me/devices")
    suspend fun registerDevice(@Body body: RegisterDeviceRequest): RegisterDeviceResponse

    /** Optional connectivity probe. */
    @GET("/")
    suspend fun getRoot(): ResponseBody
}

