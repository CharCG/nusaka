package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.dto.UpdateProfileRequest
import com.nusaka.app.data.remote.mapAuthError
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.data.remote.toDomain
import com.nusaka.app.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(private val api: ApiService) : UserRepository {
    override suspend fun getProfile() = safeApiCall({ api.getProfile() }) { it!!.toDomain() }

    override suspend fun updateProfile(username: String?, nickname: String?) =
        safeApiCall({ api.updateProfile(UpdateProfileRequest(username, nickname)) }) { it!!.toDomain() }
            .mapAuthError()
}
