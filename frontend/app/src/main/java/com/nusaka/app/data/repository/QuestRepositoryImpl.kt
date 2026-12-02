package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.inIndonesian
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.data.remote.toDomain
import com.nusaka.app.domain.repository.QuestRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuestRepositoryImpl @Inject constructor(private val api: ApiService) : QuestRepository {
    override suspend fun getQuests() =
        safeApiCall({ api.getQuests() }) { list -> list.orEmpty().map { it.toDomain() } }

    override suspend fun claim(questId: String) =
        safeApiCall({ api.claimQuest(questId) }) { }.inIndonesian()
}
