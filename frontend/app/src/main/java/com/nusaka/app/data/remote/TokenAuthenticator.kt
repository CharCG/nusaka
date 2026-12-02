package com.nusaka.app.data.remote

import com.nusaka.app.BuildConfig
import com.nusaka.app.data.local.TokenStore
import com.nusaka.app.data.remote.dto.ApiResponse
import com.nusaka.app.data.remote.dto.RefreshRequest
import com.nusaka.app.data.remote.dto.TokenDto
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStore: TokenStore,
    private val json: Json,
) : Authenticator {
    private val client = OkHttpClient()
    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (path.contains("/auth/")) return null
        if (response.priorResponse != null) return null

        val sent = response.request.header("Authorization")?.removePrefix("Bearer ")
        synchronized(lock) {
            val current = runBlocking { tokenStore.currentToken() } ?: return null
            if (current != sent) return response.request.withToken(current)

            val refresh = runBlocking { tokenStore.currentRefreshToken() } ?: return null
            when (val outcome = refresh(refresh)) {
                is RefreshOutcome.Success -> {
                    runBlocking { tokenStore.saveTokens(outcome.tokens.accessToken, outcome.tokens.refreshToken) }
                    return response.request.withToken(outcome.tokens.accessToken)
                }
                RefreshOutcome.Rejected -> {
                    runBlocking { tokenStore.clearToken() }
                    return null
                }
                RefreshOutcome.TransientFailure -> return null
            }
        }
    }

    private sealed interface RefreshOutcome {
        data class Success(val tokens: TokenDto) : RefreshOutcome
        data object Rejected : RefreshOutcome
        data object TransientFailure : RefreshOutcome
    }

    private fun refresh(refreshToken: String): RefreshOutcome = try {
        val body = json.encodeToString(RefreshRequest.serializer(), RefreshRequest(refreshToken))
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(BuildConfig.BASE_URL + "auth/refresh").post(body).build()
        client.newCall(request).execute().use { r ->
            when {
                r.code == 401 || r.code == 403 -> RefreshOutcome.Rejected
                !r.isSuccessful -> RefreshOutcome.TransientFailure
                else -> {
                    val data = runCatching {
                        json.decodeFromString(ApiResponse.serializer(TokenDto.serializer()), r.body!!.string()).data
                    }.getOrNull()
                    if (data != null) RefreshOutcome.Success(data) else RefreshOutcome.TransientFailure
                }
            }
        }
    } catch (_: Exception) {
        RefreshOutcome.TransientFailure
    }

    private fun Request.withToken(token: String) = newBuilder().header("Authorization", "Bearer $token").build()
}
