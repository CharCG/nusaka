package com.nusaka.app.ui.common

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nusaka.app.domain.model.UserStats
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun DepthSurface(
    modifier: Modifier = Modifier,
    color: Color,
    depthColor: Color?,
    shape: Shape = RoundedCornerShape(D.RadiusMd),
    border: BorderStroke? = null,
    depth: Dp = D.Depth,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hasDepth = depthColor != null
    val down = if (pressed && hasDepth) depth else 0.dp

    Box(
        modifier
            .then(if (onClick != null) Modifier.clickable(interaction, indication = null, enabled = enabled, onClick = onClick) else Modifier)
            .padding(bottom = if (hasDepth) depth else 0.dp),
    ) {
        if (hasDepth) {
            Box(Modifier.matchParentSize().offset(y = depth).clip(shape).background(depthColor!!))
        }
        Box(
            Modifier
                .matchParentSize()
                .offset(y = down)
                .clip(shape)
                .background(color)
                .then(if (border != null) Modifier.border(border, shape) else Modifier),
        )
        Box(Modifier.offset(y = down), contentAlignment = Alignment.Center, content = content)
    }
}

enum class ButtonStyle { Primary, Secondary, Tertiary, Outline, Ghost, Success, Danger, Disabled }

enum class ButtonSize { Large, Small }

private data class ButtonColors(val bg: Color, val depth: Color?, val text: Color, val border: Color? = null)

private fun ButtonStyle.colors() = when (this) {
    ButtonStyle.Primary -> ButtonColors(C.Primary, C.PrimaryDepth, C.TextPrimary)
    ButtonStyle.Secondary -> ButtonColors(C.Secondary, C.SecondaryDepth, C.TextPrimary)
    ButtonStyle.Tertiary -> ButtonColors(C.Surface, C.DepthNeutral, C.TextPrimary, C.DepthNeutral)
    ButtonStyle.Outline -> ButtonColors(C.Surface, C.PrimaryDepth, C.TextPrimary, C.PrimaryDepth)
    ButtonStyle.Ghost -> ButtonColors(C.Surface, C.DepthNeutral, C.SecondaryText)
    ButtonStyle.Success -> ButtonColors(C.SuccessStrong, C.SuccessDepth, C.OnColor)
    ButtonStyle.Danger -> ButtonColors(C.Danger, C.DangerDepth, C.TextPrimary)
    ButtonStyle.Disabled -> ButtonColors(C.Border, null, C.TextSecondary)
}

@Composable
fun NusakaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    size: ButtonSize = ButtonSize.Large,
    leading: (@Composable () -> Unit)? = null,
) {
    val s = if (!enabled) ButtonStyle.Disabled else style
    val c = s.colors()
    val large = size == ButtonSize.Large
    DepthSurface(
        modifier = if (large) modifier.fillMaxWidth() else modifier.minimumInteractiveComponentSize(),
        color = c.bg,
        depthColor = c.depth,
        border = c.border?.let { BorderStroke(2.dp, it) },
        onClick = { if (!loading) onClick() },
        enabled = enabled && !loading,
    ) {
        Row(
            (if (large) Modifier.fillMaxWidth().height(54.dp) else Modifier.height(40.dp).padding(horizontal = 14.dp)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    Modifier.size(if (large) 22.dp else 20.dp),
                    strokeWidth = if (large) 3.dp else 2.dp,
                    color = c.text,
                )
            } else {
                if (leading != null) { leading(); Spacer(Modifier.width(if (large) 12.dp else 4.dp)) }
                Text(text, style = if (large) T.Button else T.Button.copy(fontSize = 16.sp), color = c.text)
            }
        }
    }
}

@Composable
fun NusakaTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helper: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    onFocusLost: (() -> Unit)? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    leadingIcon: NusakaIcon? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var showPassword by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (wasFocused && !focused) onFocusLost?.invoke()
        wasFocused = focused
    }
    val shape = RoundedCornerShape(D.RadiusMd)

    val (bg, borderColor) = when {
        !enabled -> C.Subtle to C.Border
        error != null -> C.DangerSoft to C.Danger
        focused -> C.Surface to C.Primary
        else -> C.Surface to C.Border
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = T.Label, color = if (enabled) C.TextPrimary else C.TextSecondary)
        Box(
            Modifier
                .fillMaxWidth()
                .then(if (focused && error == null) Modifier.border(3.dp, C.PrimarySoft, RoundedCornerShape(D.RadiusMd + 3.dp)).padding(3.dp) else Modifier.padding(3.dp))
                .padding(horizontal = 0.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(shape)
                    .background(bg)
                    .border(2.dp, borderColor, shape)
                    .padding(
                        start = 16.dp,
                        end = if (isPassword) 3.dp else 16.dp,
                        top = if (isPassword) 3.dp else 14.dp,
                        bottom = if (isPassword) 3.dp else 14.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    NIcon(leadingIcon, size = 20.dp, tint = if (focused) C.SecondaryText else C.TextPlaceholder)
                    Spacer(Modifier.width(12.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = T.Body, color = C.TextPlaceholder)
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = minLines == 1,
                        minLines = minLines,
                        textStyle = T.Body.copy(color = C.TextPrimary),
                        cursorBrush = SolidColor(C.SecondaryDepth),
                        interactionSource = interaction,
                        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                            imeAction = imeAction,
                            capitalization = capitalization,
                        ),
                        keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                            .semantics { if (error != null) this.error(error) },
                    )
                }
                if (isPassword) {
                    Box(
                        Modifier.padding(start = 2.dp).size(48.dp).clip(CircleShape)
                            .clickable(role = Role.Button) { showPassword = !showPassword },
                        contentAlignment = Alignment.Center,
                    ) {
                        NIcon(
                            if (showPassword) NusakaIcons.PasswordHide else NusakaIcons.PasswordShow,
                            size = 22.dp,
                            tint = C.TextSecondary,
                            contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                        )
                    }
                }
            }
        }
        val bottom = error ?: helper
        if (bottom != null) Text(
            bottom, style = T.Label, color = if (error != null) C.DangerText else C.TextSecondary,
            modifier = if (error != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
        )
    }
}

@Composable
fun StatPill(
    icon: NusakaIcon, value: String, bg: Color, depth: Color, valueColor: Color,
    iconColor: Color = Color.Unspecified, onClick: (() -> Unit)? = null, description: String? = null,
) {
    DepthSurface(
        modifier = Modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .then(if (description != null) Modifier.clearAndSetSemantics { contentDescription = description } else Modifier),
        color = bg, depthColor = depth, shape = CircleShape, depth = 3.dp, onClick = onClick,
    ) {
        Row(Modifier.padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NIcon(icon, size = 20.dp, tint = iconColor)
            Spacer(Modifier.width(4.dp))
            Text(value, style = T.Stat, color = valueColor, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun LanguagePill(name: String, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    DepthSurface(
        modifier = modifier.then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier),
        color = C.Surface, depthColor = C.DepthNeutral, shape = CircleShape, depth = 3.dp,
        border = BorderStroke(2.dp, C.DepthNeutral), onClick = onClick,
    ) {
        Row(Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(C.Primary), contentAlignment = Alignment.Center) {
                Text(name.take(1), style = T.Label)
            }
            Spacer(Modifier.width(8.dp))
            Text(name, style = T.Label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(6.dp))
            NIcon(NusakaIcons.ChevronDown, size = 16.dp, tint = C.TextSecondary)
        }
    }
}

@Composable
fun StatsBar(
    stats: UserStats,
    modifier: Modifier = Modifier,
    languageName: String? = "Jawa",
    title: String? = null,
    onGemsClick: (() -> Unit)? = null,
    onLanguageClick: (() -> Unit)? = null,
    onStreakClick: (() -> Unit)? = null,
    onEnergyClick: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().background(C.Surface)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                languageName != null -> LanguagePill(languageName, onLanguageClick, Modifier.weight(1f, fill = false))
                title != null -> Text(title, style = T.H2, modifier = Modifier.semantics { heading() })
                else -> Spacer(Modifier)
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatPill(NusakaIcons.Streak, "${stats.currentStreak}", C.StreakSoft, C.StreakDepth, C.SecondaryText,
                    onClick = onStreakClick, description = "${stats.currentStreak} hari beruntun")
                StatPill(NusakaIcons.Energy, "${stats.energy}", C.EnergySoft, C.EnergyDepth, C.TextPrimary,
                    onClick = onEnergyClick, description = "${stats.energy} energi")
                StatPill(NusakaIcons.Gem, "${stats.gems}", C.GemSoft, C.GemDepth, C.DangerText, iconColor = C.Gem, onClick = onGemsClick,
                    description = "${stats.gems} permata" + if (onGemsClick != null) ", buka toko" else "")
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border))
    }
}

data class NavItem(
    val route: String,
    val label: String,
    val icon: NusakaIcon,
    val activeIcon: NusakaIcon = icon,
    val center: Boolean = false,
)

@Composable
fun NusakaBottomNav(items: List<NavItem>, currentRoute: String?, onSelect: (NavItem) -> Unit) {
    Column(Modifier.fillMaxWidth().background(C.Surface)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 4.dp)) {
            items.forEach { item ->
                val active = item.route == currentRoute
                if (item.center) NavGaruTab(item, active, Modifier.weight(1f)) { onSelect(item) }
                else NavTab(item, active, Modifier.weight(1f)) { onSelect(item) }
            }
        }
    }
}

private val NavIconSize = 26.dp
private val NavIndicator = Modifier.size(width = 18.dp, height = 4.dp)

@Composable
private fun NavLabel(label: String, active: Boolean) {
    Text(
        label,
        style = if (active) T.CaptionBold else T.Caption,
        color = if (active) C.SecondaryText else C.TextSecondary,
        maxLines = 1, softWrap = false,
    )
}

@Composable
private fun NavTab(item: NavItem, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(120), label = "nav-press")
    val pill by animateColorAsState(if (active) C.Primary else Color.Transparent, tween(180), label = "nav-pill")
    Column(
        modifier
            .heightIn(min = 64.dp)
            .selectable(
                selected = active,
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 36.dp),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
            NIcon(if (active) item.activeIcon else item.icon, size = NavIconSize)
        }
        NavLabel(item.label, active)
        Box(NavIndicator.clip(CircleShape).background(pill))
    }
}

@Composable
private fun NavGaruTab(item: NavItem, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(120), label = "garu-press")
    val reduced = rememberReducedMotion()
    val hop = remember { Animatable(0f) }
    var wasActive by remember { mutableStateOf(active) }
    val garu = rememberGaruController()
    LaunchedEffect(active) {
        if (active && !wasActive && !reduced) {
            garu.play(GaruAction.Happy)
            hop.animateTo(-10f, tween(140))
            hop.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 500f))
        }
        wasActive = active
    }
    val face by animateColorAsState(if (active) C.Primary else C.Surface, tween(180), label = "garu-face")
    val ring by animateColorAsState(if (active) C.Surface else C.Primary, tween(180), label = "garu-ring")
    val depth = if (active) 5.dp else 3.dp
    Column(
        modifier
            .heightIn(min = 64.dp)
            .selectable(selected = active, interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(NavIconSize), contentAlignment = Alignment.TopCenter) {
            Box(
                Modifier
                    .wrapContentSize(unbounded = true, align = Alignment.TopCenter)
                    .offset(y = (-50).dp)
                    .requiredSize(72.dp, 72.dp + depth)
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationY = hop.value * density }
                    .clearAndSetSemantics {}
                    .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            ) {
                Box(Modifier.align(Alignment.BottomCenter).size(72.dp).clip(CircleShape).background(C.PrimaryDepth))
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ring)
                        .padding(if (active) 4.dp else 3.dp)
                        .clip(CircleShape)
                        .background(face),
                    contentAlignment = Alignment.Center,
                ) {
                    GaruAnimated(Modifier.size(52.dp), controller = garu, tapAction = null)
                }
            }
        }
        NavLabel(item.label, active)
        Box(NavIndicator)
    }
}

enum class LevelState { Current, Available, Complete, Locked }

@Composable
fun LevelNode(title: String, state: LevelState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val locked = state == LevelState.Locked
    Column(modifier.width(140.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state == LevelState.Current) {
            Box(
                Modifier.clip(RoundedCornerShape(D.RadiusSm)).background(C.Surface)
                    .border(2.dp, C.Border, RoundedCornerShape(D.RadiusSm)).padding(horizontal = 12.dp, vertical = 2.dp),
            ) { Text("Mulai", style = T.Caption) }
        }
        DepthSurface(
            modifier = Modifier.size(72.dp, 76.dp),
            color = if (locked) C.Locked else C.Primary,
            depthColor = if (locked) C.LockedDepth else C.PrimaryDepth,
            shape = CircleShape,
            border = if (state == LevelState.Current) BorderStroke(6.dp, C.PrimarySoft) else null,
            onClick = if (locked) null else onClick,
        ) {
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                NIcon(
                    when (state) { LevelState.Complete -> NusakaIcons.Check; LevelState.Locked -> NusakaIcons.Lock; else -> NusakaIcons.Play },
                    size = 28.dp,
                    tint = if (locked) C.TextSecondary else C.TextPrimary,
                )
            }
        }
        Text(
            title, style = T.Label, textAlign = TextAlign.Center,
            color = if (locked) C.TextSecondary else C.TextPrimary,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(C.Page).padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun NusakaProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    track: Color = C.Border,
    fill: Color = C.Primary,
) {
    Box(modifier.height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).clip(CircleShape).background(fill))
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            NusakaIconButton(NusakaIcons.Back, "Kembali", onBack, tint = C.TextPrimary)
            Spacer(Modifier.width(4.dp))
        }
        if (title.isNotEmpty()) Text(title, style = T.H3, modifier = Modifier.semantics { heading() })
    }
}

@Composable
fun NusakaCard(
    modifier: Modifier = Modifier,
    color: Color = C.Surface,
    depthColor: Color = C.DepthNeutral,
    border: Color? = depthColor,
    radius: Dp = D.RadiusLg,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) = DepthSurface(
    modifier = modifier, color = color, depthColor = depthColor, shape = RoundedCornerShape(radius),
    border = border?.let { BorderStroke(2.dp, it) }, onClick = onClick, content = content,
)

@SuppressLint("DiscouragedApi")
@Composable
fun AssetImage(name: String, fallbackEmoji: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Fit) {
    val context = LocalContext.current
    val id = remember(name) { context.resources.getIdentifier(name, "drawable", context.packageName) }
    if (id != 0) {
        Image(painterResource(id), contentDescription = null, modifier = modifier, contentScale = contentScale)
    } else {
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            Text(fallbackEmoji, fontSize = (maxWidth.value * 0.55f).coerceAtLeast(16f).sp)
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        GaruAnimated(Modifier.size(120.dp), tapAction = null)
        Spacer(Modifier.height(16.dp))
        CircularProgressIndicator(color = C.Secondary)
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(D.ScreenMargin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NIcon(NusakaIcons.Error, size = 64.dp)
        Spacer(Modifier.height(12.dp))
        Text("Ups, ada masalah", style = T.H4)
        Spacer(Modifier.height(4.dp))
        Text(message, style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        NusakaButton("Coba lagi", onClick = onRetry, style = ButtonStyle.Tertiary)
    }
}

@Composable
fun <T> StateContent(
    state: UiState<T>,
    onRetry: () -> Unit,
    loading: @Composable () -> Unit = { PageSkeleton() },
    content: @Composable (T) -> Unit,
) {
    when (state) {
        UiState.Loading -> loading()
        is UiState.Error -> ErrorBox(state.message, onRetry)
        is UiState.Success -> content(state.data)
    }
}

@Composable
fun NusakaIconButton(
    icon: NusakaIcon,
    contentDescription: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    tint: Color = C.TextSecondary,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        NIcon(icon, size = iconSize, tint = if (onClick != null) tint else C.TextDisabled, contentDescription = contentDescription)
    }
}

enum class ChoiceState { Idle, Selected, Correct, Wrong, Matched }

private data class TileColors(val bg: Color, val border: Color, val depth: Color?, val text: Color)

private fun ChoiceState.colors() = when (this) {
    ChoiceState.Idle -> TileColors(C.Surface, C.DepthNeutral, C.DepthNeutral, C.TextPrimary)
    ChoiceState.Selected -> TileColors(C.PrimarySoft, C.PrimaryDepth, C.PrimaryDepth, C.TextPrimary)
    ChoiceState.Correct -> TileColors(C.Success, C.SuccessDepth, C.SuccessDepth, C.SuccessDepth)
    ChoiceState.Wrong -> TileColors(C.DangerSoft, C.DangerDepth, C.DangerDepth, C.DangerText)
    ChoiceState.Matched -> TileColors(C.Subtle, C.Border, null, C.TextDisabled)
}

@Composable
fun ChoiceTile(
    text: String,
    state: ChoiceState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
) {
    val c = state.colors()
    DepthSurface(
        modifier = modifier,
        color = c.bg,
        depthColor = c.depth,
        shape = RoundedCornerShape(D.RadiusMd),
        border = BorderStroke(2.dp, c.border),
        onClick = onClick,
    ) {
        Text(
            text,
            style = if (compact) T.Label else T.BodyBold,
            color = c.text,
            textAlign = textAlign,
            modifier = (if (compact) Modifier else Modifier.fillMaxWidth())
                .padding(horizontal = if (compact) 14.dp else 16.dp, vertical = if (compact) 12.dp else 14.dp),
        )
    }
}

@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(D.RadiusLg))
            .background(C.Surface)
            .border(2.dp, C.Border, RoundedCornerShape(D.RadiusLg))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) { Text(text, style = T.BodyLarge) }
}

@Composable
fun FeedbackBar(
    correct: Boolean,
    correctAnswer: String?,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .background(if (correct) C.Success else C.DangerSoft)
            .navigationBarsPadding()
            .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(if (correct) C.SuccessStrong else C.DangerText),
                contentAlignment = Alignment.Center,
            ) { NIcon(if (correct) NusakaIcons.Check else NusakaIcons.Close, size = 18.dp, tint = C.OnColor) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    title ?: if (correct) "Mantap!" else "Kurang tepat",
                    style = T.H4,
                    color = if (correct) C.SuccessDepth else C.DangerText,
                )
                if (!correct && !correctAnswer.isNullOrBlank()) {
                    Text("Jawaban benar: $correctAnswer", style = T.Body, color = C.DangerText)
                }
            }
        }
        NusakaButton(
            if (correct) "Lanjut" else "Mengerti",
            onClick = onContinue,
            style = if (correct) ButtonStyle.Success else ButtonStyle.Danger,
        )
    }
}

@Composable
fun InitialAvatar(name: String, size: Dp, modifier: Modifier = Modifier, bg: Color = C.Subtle) {
    Box(modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(
            name.trim().take(1).uppercase(),
            style = if (size >= 64.dp) T.H2 else if (size >= 48.dp) T.H4 else T.Label,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
fun NusakaDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    dismissText: String? = null,
    icon: NusakaIcon? = null,
    confirmStyle: ButtonStyle = ButtonStyle.Primary,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(D.RadiusXl))
                .background(C.Surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (icon != null) NIcon(icon, size = 56.dp)
            Text(title, style = T.H3, textAlign = TextAlign.Center)
            if (message != null) Text(message, style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
            content?.invoke(this)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NusakaButton(confirmText, onClick = onConfirm, style = confirmStyle)
                if (dismissText != null) NusakaButton(dismissText, onClick = onDismiss, style = ButtonStyle.Ghost)
            }
        }
    }
}

@Composable
fun Modifier.shimmer(): Modifier {
    val reduced = rememberReducedMotion()
    val x = if (reduced) 0f else rememberInfiniteTransition(label = "shimmer").animateFloat(
        -1f, 2f,
        infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmer-x",
    ).value
    return drawWithContent {
        drawContent()
        if (!reduced) {
            val w = size.width
            drawRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)),
                    start = Offset(x * w - w * 0.4f, 0f),
                    end = Offset(x * w + w * 0.4f, size.height),
                ),
            )
        }
    }
}

@Composable
fun SkeletonBlock(modifier: Modifier, shape: Shape = RoundedCornerShape(8.dp)) {
    Box(modifier.clip(shape).background(C.Subtle))
}

@Composable
fun PageSkeleton(modifier: Modifier = Modifier, rows: Int = 6) {
    Column(
        modifier.fillMaxSize().background(C.Page).shimmer().padding(horizontal = D.ScreenMargin, vertical = D.ScreenMargin)
            .semantics { contentDescription = "Memuat" },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SkeletonBlock(Modifier.width(140.dp).height(30.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(D.RadiusLg))
        repeat(rows) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkeletonBlock(Modifier.size(48.dp), CircleShape)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(14.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.45f).height(12.dp))
                }
            }
        }
    }
}
