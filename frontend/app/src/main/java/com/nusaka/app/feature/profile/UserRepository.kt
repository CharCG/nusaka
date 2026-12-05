package com.nusaka.app.feature.profile

import com.nusaka.app.core.model.UserStats
import com.nusaka.app.core.network.mapAuthError
import com.nusaka.app.core.network.safeApiCall
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class Achievement(
    val code: String,
    val name: String,
    val description: String?,
)

data class User(
    val id: String,
    val username: String,
    val nickname: String?,
    val email: String,
    val stats: UserStats,
    val streakFreeze: Int,
    val achievements: List<Achievement>,
    val joinedAt: LocalDate? = null,
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username
}

interface UserRepository {
    suspend fun getProfile(): Result<User>
    suspend fun updateProfile(username: String?, nickname: String?): Result<User>
}

@Singleton
class UserRepositoryImpl @Inject constructor(private val api: UserApi) : UserRepository {
    override suspend fun getProfile() = safeApiCall({ api.getProfile() }) { it!!.toDomain() }

    override suspend fun updateProfile(username: String?, nickname: String?) =
        safeApiCall({ api.updateProfile(UpdateProfileRequest(username, nickname)) }) { it!!.toDomain() }
            .mapAuthError()
}
