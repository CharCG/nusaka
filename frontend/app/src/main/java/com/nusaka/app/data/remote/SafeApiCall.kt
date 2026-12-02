package com.nusaka.app.data.remote

import com.nusaka.app.data.remote.dto.ApiResponse
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException

suspend fun <T, R> safeApiCall(call: suspend () -> ApiResponse<T>, map: (T?) -> R): Result<R> = try {
    Result.success(map(call().data))
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    val message = runCatching {
        val body = e.response()?.errorBody()?.string().orEmpty()
        when (val msg = Json.parseToJsonElement(body).let { it as JsonObject }["message"]) {
            is JsonPrimitive -> msg.content
            is JsonArray -> msg.firstOrNull()?.jsonPrimitive?.content
            else -> null
        }
    }.getOrNull()
    Result.failure(Exception(message ?: "Terjadi kesalahan (${e.code()})"))
} catch (e: IOException) {
    Result.failure(Exception("Tidak dapat terhubung ke server"))
} catch (e: Exception) {
    Result.failure(Exception(e.message ?: "Terjadi kesalahan"))
}
