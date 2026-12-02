package com.nusaka.app.ui.feature.shop

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.ShopItem
import com.nusaka.app.domain.model.User
import com.nusaka.app.domain.repository.ShopRepository
import com.nusaka.app.domain.repository.UserRepository
import com.nusaka.app.ui.common.UiState
import com.nusaka.app.ui.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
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

    init { load() }

    fun load() = viewModelScope.launch {
        val u = async { users.getProfile() }
        val i = async { shop.getItems() }
        state = u.await().map { user -> ShopData(user, i.await().getOrDefault(emptyList())) }.toUiState()
    }

    fun buy(item: ShopItem) = viewModelScope.launch {
        shop.purchase(item.id).fold(
            onSuccess = { message = ShopMessage("Berhasil!", "Kamu membeli ${item.name}."); load() },
            onFailure = { message = ShopMessage("Gagal membeli", it.message) },
        )
    }

    fun dismiss() { message = null }
}
