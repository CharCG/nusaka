package com.nusaka.app.feature.shop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.feature.shop.ShopItem
import com.nusaka.app.feature.profile.User
import com.nusaka.app.feature.shop.ShopRepository
import com.nusaka.app.feature.profile.UserRepository
import com.nusaka.app.core.ui.common.UiState
import com.nusaka.app.core.ui.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShopData(val user: User, val items: List<ShopItem>)

data class ShopMessage(val title: String, val body: String?)

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val shop: ShopRepository,
    private val users: UserRepository,
) : ViewModel() {
    var state by mutableStateOf<UiState<ShopData>>(UiState.Loading); private set
    var message by mutableStateOf<ShopMessage?>(null); private set
    var buyingId by mutableStateOf<String?>(null); private set

    init {
        viewModelScope.launch {
            users.user.filterNotNull().collect { u ->
                (state as? UiState.Success)?.let { state = UiState.Success(it.data.copy(user = u)) }
            }
        }
        load()
    }

    fun load() = viewModelScope.launch {
        if (state !is UiState.Success) state = UiState.Loading
        state = coroutineScope {
            val u = async { users.getProfile() }
            val i = async { shop.getItems() }
            val userRes = u.await()
            val itemsRes = i.await()
            runCatching { ShopData(userRes.getOrThrow(), itemsRes.getOrThrow()) }.toUiState()
        }
    }

    fun buy(item: ShopItem) {
        if (buyingId != null) return
        buyingId = item.id
        viewModelScope.launch {
            shop.purchase(item.id).fold(
                onSuccess = { message = ShopMessage("Berhasil!", "${item.name} sudah ditambahkan!"); load() },
                onFailure = { message = ShopMessage("Gagal membeli", it.message) },
            )
            buyingId = null
        }
    }

    fun dismiss() { message = null }
}
