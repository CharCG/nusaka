package com.nusaka.app.feature.shop

import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class ShopItemType { ENERGY, GEMS, STREAK_FREEZE }

data class ShopItem(
    val id: String,
    val name: String,
    val description: String?,
    val type: ShopItemType,
    val price: Int,
    val amount: Int,
)

interface ShopRepository {
    suspend fun getItems(): Result<List<ShopItem>>
    suspend fun purchase(itemId: String): Result<Unit>
}

@Singleton
class ShopRepositoryImpl @Inject constructor(private val api: ShopApi) : ShopRepository {
    override suspend fun getItems() =
        safeApiCall({ api.getShopItems() }) { l -> l.orEmpty().map { it.toDomain() } }

    override suspend fun purchase(itemId: String) =
        safeApiCall({ api.purchase(itemId, PurchaseRequest(UUID.randomUUID().toString())) }) { }.inIndonesian()
}
