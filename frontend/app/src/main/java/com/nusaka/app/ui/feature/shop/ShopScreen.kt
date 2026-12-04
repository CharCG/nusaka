package com.nusaka.app.ui.feature.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nusaka.app.domain.model.ShopItem
import com.nusaka.app.domain.model.ShopItemType
import com.nusaka.app.ui.common.ButtonSize
import com.nusaka.app.ui.common.NIcon
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.common.NusakaCard
import com.nusaka.app.ui.common.NusakaDialog
import com.nusaka.app.ui.common.NusakaIcon
import com.nusaka.app.ui.common.NusakaIconButton
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.SkeletonBlock
import com.nusaka.app.ui.common.StatPill
import com.nusaka.app.ui.common.StateContent
import com.nusaka.app.ui.common.UiState
import com.nusaka.app.ui.common.shimmer
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

private data class InventoryItem(val icon: NusakaIcon, val name: String, val amount: Int, val soft: Color)

private val sections = listOf(
    ShopItemType.ENERGY to "Energi",
    ShopItemType.GEMS to "Permata",
    ShopItemType.STREAK_FREEZE to "Beruntun",
)

@Composable
fun ShopScreen(onBack: () -> Unit, vm: ShopViewModel = hiltViewModel()) {
    vm.message?.let {
        NusakaDialog(title = it.title, message = it.body, confirmText = "Oke", onConfirm = vm::dismiss, onDismiss = vm::dismiss)
    }

    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = D.ScreenMargin, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NusakaIconButton(NusakaIcons.Back, "Kembali", onBack, tint = C.TextPrimary)
            Spacer(Modifier.width(4.dp))
            Text("Toko", style = T.H3, modifier = Modifier.weight(1f))
            (vm.state as? UiState.Success)?.data?.user?.stats?.gems?.let { gems ->
                StatPill(NusakaIcons.Gem, "$gems", C.GemSoft, C.GemDepth, C.DangerText, iconColor = C.Gem)
            }
        }

        Box(Modifier.weight(1f)) {
            StateContent(vm.state, onRetry = { vm.load() }, loading = { ShopSkeleton() }) { data ->
                val gems = data.user.stats.gems
                val inventory = listOf(
                    InventoryItem(NusakaIcons.StreakFreeze, "Pembeku Beruntun", data.user.streakFreeze, C.Subtle),
                )
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "h-inventory") {
                        Text(
                            "Inventaris",
                            style = T.Label,
                            color = C.TextSecondary,
                            modifier = Modifier.padding(horizontal = D.ScreenMargin).padding(top = 8.dp).semantics { heading() },
                        )
                    }
                    item(key = "inventory-row") {
                        LazyRow(
                            Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = D.ScreenMargin),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(inventory, key = { it.name }) { inv -> InventoryCard(inv) }
                        }
                    }
                    sections.forEach { (type, label) ->
                        val list = data.items.filter { it.type == type }
                        if (list.isNotEmpty()) {
                            item(key = "h-$type") {
                                Text(
                                    label,
                                    style = T.Label,
                                    color = C.TextSecondary,
                                    modifier = Modifier.padding(horizontal = D.ScreenMargin).padding(top = 12.dp).semantics { heading() },
                                )
                            }
                            items(list, key = { it.id }) { item ->
                                ShopRow(
                                    item = item,
                                    canBuy = gems >= item.price && vm.buyingId == null,
                                    buying = vm.buyingId == item.id,
                                    onBuy = { vm.buy(item) },
                                    modifier = Modifier.padding(horizontal = D.ScreenMargin),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryCard(item: InventoryItem, modifier: Modifier = Modifier) {
    val hasStock = item.amount > 0
    NusakaCard(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "${item.name}, jumlah ${item.amount}"
        },
    ) {
        Column(
            Modifier.size(128.dp).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "x${item.amount}",
                    style = T.CaptionBold,
                    color = if (hasStock) C.SecondaryText else C.TextSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (hasStock) C.PrimarySoft else C.Subtle)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(42.dp).clip(CircleShape).background(item.soft), contentAlignment = Alignment.Center) {
                NIcon(item.icon, size = 22.dp)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                item.name,
                style = T.CaptionBold,
                color = C.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShopRow(
    item: ShopItem,
    canBuy: Boolean,
    buying: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, soft) = when (item.type) {
        ShopItemType.ENERGY -> NusakaIcons.Energy to C.EnergySoft
        ShopItemType.GEMS -> NusakaIcons.Gem to C.GemSoft
        ShopItemType.STREAK_FREEZE -> NusakaIcons.StreakFreeze to C.Subtle
    }
    NusakaCard(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(soft), contentAlignment = Alignment.Center) {
                NIcon(icon, size = 26.dp, tint = if (item.type == ShopItemType.GEMS) C.Gem else Color.Unspecified)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = T.BodyBold)
                item.description?.let { Text(it, style = T.Caption, color = C.TextSecondary) }
            }
            Spacer(Modifier.width(12.dp))
            PriceButton(item.price, canBuy, buying, onBuy, Modifier.semantics {
                contentDescription = "Beli ${item.name} seharga ${item.price} permata"
            })
        }
    }
}

@Composable
private fun PriceButton(price: Int, enabled: Boolean, loading: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) =
    NusakaButton(
        "$price", onClick = onClick, modifier = modifier, enabled = enabled, loading = loading, size = ButtonSize.Small,
        leading = { NIcon(NusakaIcons.Gem, size = 16.dp, tint = if (enabled) C.TextPrimary else C.TextSecondary) },
    )

@Composable
private fun ShopSkeleton() {
    Column(
        Modifier.fillMaxSize().shimmer().padding(horizontal = D.ScreenMargin).semantics { contentDescription = "Memuat toko" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        SkeletonBlock(Modifier.width(96.dp).height(14.dp))
        SkeletonBlock(Modifier.size(128.dp), RoundedCornerShape(D.RadiusLg))
        repeat(2) {
            Spacer(Modifier.height(8.dp))
            SkeletonBlock(Modifier.width(120.dp).height(14.dp))
            repeat(3) {
                Row(
                    Modifier.fillMaxWidth().height(80.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBlock(Modifier.size(52.dp), RoundedCornerShape(D.RadiusMd))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.55f).height(16.dp))
                        SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(12.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    SkeletonBlock(Modifier.size(72.dp, 40.dp), RoundedCornerShape(D.RadiusMd))
                }
            }
        }
    }
}
