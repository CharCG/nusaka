package com.nusaka.app.data.repository

import com.nusaka.app.data.remote.ApiService
import com.nusaka.app.data.remote.dto.PurchaseRequest
import com.nusaka.app.data.remote.inIndonesian
import com.nusaka.app.data.remote.safeApiCall
import com.nusaka.app.data.remote.toDomain
import com.nusaka.app.domain.repository.ShopRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShopRepositoryImpl @Inject constructor(private val api: ApiService) : ShopRepository {
    override suspend fun getItems() =
        safeApiCall({ api.getShopItems() }) { l -> l.orEmpty().map { it.toDomain() } }

    override suspend fun purchase(itemId: String) =
        safeApiCall({ api.purchase(itemId, PurchaseRequest(UUID.randomUUID().toString())) }) { }.inIndonesian()
}
