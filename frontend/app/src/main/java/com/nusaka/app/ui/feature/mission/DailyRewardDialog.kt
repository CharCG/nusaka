package com.nusaka.app.ui.feature.mission

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nusaka.app.R
import com.nusaka.app.domain.model.DailyRewardClaim
import com.nusaka.app.ui.common.NIcon
import com.nusaka.app.ui.common.NusakaIcon
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.rememberReducedMotion
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

private fun formatResetTime(at: Instant): String =
    at.atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("HH.mm"))

@Composable
internal fun DailyRewardDialog(
    claim: DailyRewardClaim?,
    nextAvailableAt: Instant?,
    opening: Boolean,
    onOpen: () -> Unit,
    onDone: () -> Unit,
) {
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Dialog(
        onDismissRequest = { if (!opening) onDone() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        val reduced = rememberReducedMotion()
        val opened = claim != null
        val t = if (reduced) 0f else rememberInfiniteTransition(label = "gift").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "gift-clock",
        ).value
        val twoPi = 2f * PI.toFloat()
        val bob = if (reduced || opened) 0f else sin(t * twoPi) * 6f
        val wiggle = when {
            reduced || opened -> 0f
            opening -> sin(t * twoPi * 18f) * 8f
            t < 0.2f -> sin(t / 0.2f * twoPi * 2f) * 7f * (1f - t / 0.2f)
            else -> 0f
        }
        val lid = remember { Animatable(0f) }
        LaunchedEffect(opened) {
            if (opened) { if (reduced) lid.snapTo(1f) else lid.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        }
        val reveal by animateFloatAsState(if (opened) 1f else 0f, tween(350, delayMillis = if (reduced) 0 else 300), label = "gift-reveal")
        val glow by animateFloatAsState(if (opened) 1f else 0.6f, tween(450), label = "gift-glow")
        val tapAnywhere = remember { MutableInteractionSource() }
        val tapGift = remember { MutableInteractionSource() }
        val giftPress by tapGift.collectIsPressedAsState()
        val press by animateFloatAsState(if (giftPress) 0.94f else 1f, tween(120), label = "gift-press")
        val warm = C.Primary

        Column(
            Modifier.fillMaxSize().background(C.TextPrimary)
                .clickable(tapAnywhere, indication = null, enabled = opened, onClickLabel = "Lanjut", onClick = onDone)
                .padding(bottom = maxOf(navBar, 48.dp) + 24.dp)
                .padding(horizontal = D.ScreenMargin, vertical = D.ScreenMargin)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Text("HADIAH HARIAN", style = T.CaptionBold, color = C.Primary)
            Spacer(Modifier.height(6.dp))
            Text(
                if (opened) "Hadiahmu sudah masuk!" else "Ada hadiah untukmu!",
                style = T.H2, color = C.OnColor, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.size(280.dp)
                    .clickable(
                        tapGift, indication = null, enabled = !opened && !opening, role = Role.Button,
                        onClickLabel = "Buka hadiah", onClick = onOpen,
                    )
                    .semantics { contentDescription = if (opened) "Hadiah terbuka" else "Hadiah, ketuk untuk membuka" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        Brush.radialGradient(listOf(warm.copy(alpha = 0.45f * glow), warm.copy(alpha = 0f))),
                        radius = size.minDimension / 2,
                    )
                }
                Box(
                    Modifier.size(210.dp).graphicsLayer {
                        translationY = bob.dp.toPx(); rotationZ = wiggle; scaleX = press; scaleY = press
                        transformOrigin = TransformOrigin(0.5f, 0.9f)
                    },
                ) {
                    Image(painterResource(R.drawable.gift_box), contentDescription = null, modifier = Modifier.fillMaxSize())
                    Image(
                        painterResource(R.drawable.gift_lid), contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            translationY = -lid.value * 170.dp.toPx(); translationX = lid.value * 30.dp.toPx()
                            rotationZ = 24f * lid.value; alpha = 1f - lid.value
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.TopCenter) {
                if (opened) {
                    Column(
                        Modifier.graphicsLayer { alpha = reveal; scaleX = 0.8f + 0.2f * reveal; scaleY = 0.8f + 0.2f * reveal },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RewardPill(NusakaIcons.Energy, "+${claim!!.energy} energi", C.EnergySoft, C.TextPrimary)
                            RewardPill(NusakaIcons.Gem, "+${claim.gems} permata", C.GemSoft, C.DangerText)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            nextAvailableAt?.let { "Hadiah berikutnya besok pukul ${formatResetTime(it)}." }
                                ?: "Hadiah berikutnya tersedia besok.",
                            style = T.Body,
                            color = C.Border,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Text(if (opening) "Membuka hadiah..." else "Ketuk hadiahnya untuk membuka", style = T.BodyBold, color = C.Border)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Ketuk di mana saja untuk lanjut", style = T.Label, color = C.Border,
                modifier = Modifier.graphicsLayer { alpha = reveal },
            )
        }
    }
}

@Composable
private fun RewardPill(icon: NusakaIcon, text: String, bg: Color, fg: Color) {
    Row(
        Modifier.clip(CircleShape).background(bg).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NIcon(icon, size = 18.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, style = T.Label, color = fg)
    }
}
