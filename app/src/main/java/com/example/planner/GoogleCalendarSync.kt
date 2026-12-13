package com.example.planner

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.os.Build
import com.example.planner.data.CalendarEventEntity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

@JsonClass(generateAdapter = true)
data class GoogleUserInfoResponse(
    val email: String? = null,
    val name: String? = null,
)

@JsonClass(generateAdapter = true)
data class CalendarListResponse(
    val items: List<CalendarListEntry> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CalendarListEntry(
    val id: String? = null,
    val summary: String? = null,
    val primary: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class CalendarEventsResponse(
    val items: List<GoogleCalendarEventDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventDto(
    val id: String? = null,
    val status: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val location: String? = null,
    val start: GoogleEventDateTimeDto? = null,
    val end: GoogleEventDateTimeDto? = null,
)

@JsonClass(generateAdapter = true)
data class GoogleEventDateTimeDto(
    val date: String? = null,
    val dateTime: String? = null,
    @Json(name = "timeZone") val timeZone: String? = null,
)

interface GoogleCalendarApiService {

    @GET
    suspend fun getUserInfo(
        @Url url: String = "https://www.googleapis.com/oauth2/v3/userinfo",
        @Header("Authorization") bearerToken: String,
    ): GoogleUserInfoResponse

    @GET("calendar/v3/users/me/calendarList")
    suspend fun getCalendarList(
        @Header("Authorization") bearerToken: String,
    ): CalendarListResponse

    @GET("calendar/v3/calendars/{calendarId}/events")
    suspend fun getEvents(
        @Header("Authorization") bearerToken: String,
        @Path("calendarId") calendarId: String,
        @Query("timeMin") timeMin: String,
        @Query("timeMax") timeMax: String,
        @Query("singleEvents") singleEvents: Boolean = true,
        @Query("orderBy") orderBy: String = "startTime",
        @Query("maxResults") maxResults: Int = 250,
    ): CalendarEventsResponse
}

sealed class GoogleCalendarAuthOutcome {
    data class Authorized(
        val accessToken: String,
        val connectedEmail: String?,
        val calendarId: String,
        val events: List<CalendarEventEntity>,
    ) : GoogleCalendarAuthOutcome()

    data class NeedsResolution(val intentSender: IntentSender) : GoogleCalendarAuthOutcome()

    data class Error(val message: String) : GoogleCalendarAuthOutcome()
}

/**
 * Klient na reálnu OAuth2 autorizáciu a synchronizáciu udalostí z Google Kalendára.
 */
object GoogleCalendarSyncClient {
    const val TARGET_ACCOUNT_EMAIL = "schwarz@orbis.sk"
    private const val SCOPE_CALENDAR_READONLY = "https://www.googleapis.com/auth/calendar.readonly"
    private const val SCOPE_USERINFO_EMAIL = "https://www.googleapis.com/auth/userinfo.email"

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val apiService: GoogleCalendarApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoogleCalendarApiService::class.java)
    }

    private fun buildAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope(SCOPE_CALENDAR_READONLY),
                    Scope(SCOPE_USERINFO_EMAIL),
                )
            )
            .build()
    }

    suspend fun authorizeAndSyncMonth(
        context: Context,
        existingAccessToken: String?,
        targetEmail: String,
        year: Int,
        month: Int,
    ): GoogleCalendarAuthOutcome {
        if (!existingAccessToken.isNullOrBlank()) {
            val result = fetchMonthEventsWithToken(
                accessToken = existingAccessToken,
                targetEmail = targetEmail,
                year = year,
                month = month,
            )
            if (result !is FetchOutcome.Unauthorized) {
                return when (result) {
                    is FetchOutcome.Success -> GoogleCalendarAuthOutcome.Authorized(
                        accessToken = existingAccessToken,
                        connectedEmail = result.connectedEmail,
                        calendarId = result.calendarId,
                        events = result.events,
                    )
                    is FetchOutcome.Failure -> GoogleCalendarAuthOutcome.Error(result.message)
                    FetchOutcome.Unauthorized -> GoogleCalendarAuthOutcome.Error("Vypršaný prístup.")
                }
            }
        }

        val authResult = requestAuthorization(context)
        return when (authResult) {
            is NativeAuthStep.Granted -> {
                val token = authResult.result.accessToken
                if (token.isNullOrBlank()) {
                    GoogleCalendarAuthOutcome.Error("Nepodarilo sa získať prístupový token pre Google Kalendár.")
                } else {
                    fetchWithTokenOutcome(
                        accessToken = token,
                        targetEmail = targetEmail,
                        year = year,
                        month = month,
                    )
                }
            }
            is NativeAuthStep.ResolutionRequired -> {
                GoogleCalendarAuthOutcome.NeedsResolution(authResult.intentSender)
            }
            is NativeAuthStep.Failed -> {
                GoogleCalendarAuthOutcome.Error(authResult.message)
            }
        }
    }

    suspend fun completeAuthorizationFromIntent(
        context: Context,
        intentData: Intent?,
        targetEmail: String,
        year: Int,
        month: Int,
    ): GoogleCalendarAuthOutcome {
        return try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(intentData)
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                GoogleCalendarAuthOutcome.Error("Autorizácia Google Kalendára nevrátila token.")
            } else {
                fetchWithTokenOutcome(
                    accessToken = token,
                    targetEmail = targetEmail,
                    year = year,
                    month = month,
                )
            }
        } catch (e: ApiException) {
            GoogleCalendarAuthOutcome.Error(
                "Autorizácia bola zrušená alebo zlyhala (${e.statusCode})."
            )
        } catch (e: Exception) {
            GoogleCalendarAuthOutcome.Error(
                e.localizedMessage ?: "Nepodarilo sa dokončiť prihlásenie do Google."
            )
        }
    }

    private suspend fun fetchWithTokenOutcome(
        accessToken: String,
        targetEmail: String,
        year: Int,
        month: Int,
    ): GoogleCalendarAuthOutcome {
        return when (val fetched = fetchMonthEventsWithToken(accessToken, targetEmail, year, month)) {
            is FetchOutcome.Success -> GoogleCalendarAuthOutcome.Authorized(
                accessToken = accessToken,
                connectedEmail = fetched.connectedEmail,
                calendarId = fetched.calendarId,
                events = fetched.events,
            )
            is FetchOutcome.Failure -> GoogleCalendarAuthOutcome.Error(fetched.message)
            FetchOutcome.Unauthorized -> GoogleCalendarAuthOutcome.Error(
                "Prístup ku Google Kalendáru bol zamietnutý (401)."
            )
        }
    }

    private sealed class NativeAuthStep {
        data class Granted(val result: AuthorizationResult) : NativeAuthStep()
        data class ResolutionRequired(val intentSender: IntentSender) : NativeAuthStep()
        data class Failed(val message: String) : NativeAuthStep()
    }

    private suspend fun requestAuthorization(context: Context): NativeAuthStep {
        return suspendCancellableCoroutine { continuation ->
            Identity.getAuthorizationClient(context)
                .authorize(buildAuthorizationRequest())
                .addOnSuccessListener { result ->
                    if (!continuation.isActive) return@addOnSuccessListener
                    val pendingIntent = result.pendingIntent
                    if (result.hasResolution() && pendingIntent != null) {
                        continuation.resume(NativeAuthStep.ResolutionRequired(pendingIntent.intentSender))
                    } else {
                        continuation.resume(NativeAuthStep.Granted(result))
                    }
                }
                .addOnFailureListener { error ->
                    if (!continuation.isActive) return@addOnFailureListener
                    val msg = if (error is ApiException) {
                        "Google autorizácia nedostupná (kód ${error.statusCode}). Skontrolujte Google účet v zariadení."
                    } else {
                        error.localizedMessage ?: "Chyba pri spájaní s Google účtom."
                    }
                    continuation.resume(NativeAuthStep.Failed(msg))
                }
        }
    }

    private sealed class FetchOutcome {
        data class Success(
            val connectedEmail: String?,
            val calendarId: String,
            val events: List<CalendarEventEntity>,
        ) : FetchOutcome()

        data object Unauthorized : FetchOutcome()
        data class Failure(val message: String) : FetchOutcome()
    }

    private suspend fun fetchMonthEventsWithToken(
        accessToken: String,
        targetEmail: String,
        year: Int,
        month: Int,
    ): FetchOutcome = withContext(Dispatchers.IO) {
        val bearer = "Bearer $accessToken"
        try {
            val userInfo = runCatching { apiService.getUserInfo(bearerToken = bearer) }.getOrNull()
            val signedInEmail = userInfo?.email

            val calendars = runCatching { apiService.getCalendarList(bearerToken = bearer).items }
                .getOrElse { emptyList() }

            val preferredId = calendars.firstOrNull { entry ->
                entry.id.equals(targetEmail, ignoreCase = true) ||
                    entry.summary.equals(targetEmail, ignoreCase = true)
            }?.id

            val candidateCalendarIds = buildList {
                if (!preferredId.isNullOrBlank()) add(preferredId)
                if (!signedInEmail.equals(targetEmail, ignoreCase = true)) add(targetEmail)
                add("primary")
            }.distinct()

            val (timeMinIso, timeMaxIso) = buildMonthIsoBounds(year, month)

            var chosenCalendarId = candidateCalendarIds.first()
            var response: CalendarEventsResponse? = null
            var lastError: Throwable? = null

            for (candidateId in candidateCalendarIds) {
                try {
                    response = apiService.getEvents(
                        bearerToken = bearer,
                        calendarId = candidateId,
                        timeMin = timeMinIso,
                        timeMax = timeMaxIso,
                    )
                    chosenCalendarId = candidateId
                    break
                } catch (httpEx: HttpException) {
                    if (httpEx.code() == 401) return@withContext FetchOutcome.Unauthorized
                    lastError = httpEx
                    if (httpEx.code() !in listOf(403, 404)) throw httpEx
                }
            }

            val eventsResponse = response ?: return@withContext FetchOutcome.Failure(
                "Kalendár účtu $targetEmail nie je prístupný (${lastError?.localizedMessage ?: "chyba"})."
            )

            val accountLabel = when {
                chosenCalendarId.equals(targetEmail, ignoreCase = true) -> targetEmail
                !signedInEmail.isNullOrBlank() -> signedInEmail
                else -> targetEmail
            }

            val parsedEvents = eventsResponse.items
                .filter { it.status != "cancelled" }
                .mapNotNull { dto ->
                    parseGoogleEventDto(
                        dto = dto,
                        calendarId = chosenCalendarId,
                        accountEmail = accountLabel,
                        fallbackYear = year,
                        fallbackMonth = month,
                    )
                }

            FetchOutcome.Success(
                connectedEmail = accountLabel,
                calendarId = chosenCalendarId,
                events = parsedEvents,
            )
        } catch (httpEx: HttpException) {
            if (httpEx.code() == 401) {
                FetchOutcome.Unauthorized
            } else {
                FetchOutcome.Failure("Google Calendar API chyba (${httpEx.code()}).")
            }
        } catch (e: Exception) {
            FetchOutcome.Failure(
                e.localizedMessage ?: "Nepodarilo sa načítať udalosti z Google Kalendára."
            )
        }
    }

    private fun buildMonthIsoBounds(year: Int, month: Int): Pair<String, String> {
        val startCal = Calendar.getInstance(TimeZone.getDefault()).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(startCal.time) to sdf.format(endCal.time)
    }

    private fun parseGoogleEventDto(
        dto: GoogleCalendarEventDto,
        calendarId: String,
        accountEmail: String,
        fallbackYear: Int,
        fallbackMonth: Int,
    ): CalendarEventEntity? {
        val rawId = dto.id ?: return null
        val startDto = dto.start ?: return null
        val title = dto.summary?.trim()?.ifEmpty { "UDALOSŤ" } ?: "UDALOSŤ"
        val description = dto.description?.trim().orEmpty()
        val location = dto.location?.trim().orEmpty()

        val allDayDate = startDto.date
        if (!allDayDate.isNullOrBlank()) {
            val parts = allDayDate.split("-")
            val y = parts.getOrNull(0)?.toIntOrNull() ?: fallbackYear
            val m = parts.getOrNull(1)?.toIntOrNull() ?: fallbackMonth
            val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
            val startMillis = Calendar.getInstance().apply {
                set(y, m - 1, d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            return CalendarEventEntity(
                id = "${calendarId}_$rawId",
                calendarId = calendarId,
                title = title,
                description = description,
                location = location,
                startTimeMillis = startMillis,
                endTimeMillis = startMillis + 86_400_000L,
                isAllDay = true,
                year = y,
                month = m,
                dayOfMonth = d,
                timeLabel = "CELÝ DEŇ",
                accountEmail = accountEmail,
            )
        }

        val startDateTime = startDto.dateTime ?: return null
        val startMillis = parseIsoDateTimeMillis(startDateTime) ?: return null
        val endMillis = dto.end?.dateTime?.let(::parseIsoDateTimeMillis) ?: startMillis

        val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val timeFmt = SimpleDateFormat("HH:mm", Locale.ROOT)
        val startLabel = timeFmt.format(startMillis)
        val endLabel = if (endMillis > startMillis) " – ${timeFmt.format(endMillis)}" else ""

        return CalendarEventEntity(
            id = "${calendarId}_$rawId",
            calendarId = calendarId,
            title = title,
            description = description,
            location = location,
            startTimeMillis = startMillis,
            endTimeMillis = endMillis,
            isAllDay = false,
            year = y,
            month = m,
            dayOfMonth = d,
            timeLabel = "$startLabel$endLabel",
            accountEmail = accountEmail,
        )
    }

    private fun parseIsoDateTimeMillis(isoString: String): Long? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                return OffsetDateTime.parse(isoString).toInstant().toEpochMilli()
            }
            runCatching {
                return Instant.parse(isoString).toEpochMilli()
            }
            runCatching {
                return LocalDate.parse(isoString.take(10))
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
        )
        for (pattern in patterns) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                return sdf.parse(isoString)?.time
            }
        }
        return null
    }
}
