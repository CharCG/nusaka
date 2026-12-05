package com.nusaka.app.feature.shop

import com.nusaka.app.core.network.ApiResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ShopApi {
    @GET("shop/items") suspend fun getShopItems(): ApiResponse<List<ShopItemDto>>
    @POST("shop/items/{id}/purchase") suspend fun purchase(@Path("id") id: String, @Body body: PurchaseRequest): ApiResponse<JsonElement>
}

@Serializable
data class ShopItemDto(
    val id: String, val code: String, val name: String, val description: String? = null,
    val type: String, val price: Int, val amount: Int,
)

@Serializable data class PurchaseRequest(val requestId: String)

internal fun ShopItemDto.toDomain() = ShopItem(
    id, name, description,
    runCatching { ShopItemType.valueOf(type) }.getOrDefault(ShopItemType.ENERGY),
    price, amount,
)
