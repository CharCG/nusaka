package com.nusaka.app.core.ui.common

import androidx.compose.runtime.staticCompositionLocalOf
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.nusaka.app.R
import com.nusaka.app.core.ui.theme.NusakaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private fun osc(t: Float, period: Float, phase: Float = 0f) = sin(2.0 * PI * (t / period + phase)).toFloat()

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val still = LocalGaruStill.current
    return remember(still) {
        still || Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

val LocalGaruStill = staticCompositionLocalOf { false }

private class IdleMotion(val clock: State<Float>, val blink: Animatable<Float, *>, val hop: Animatable<Float, *>, val reduced: Boolean)

@Composable
private fun rememberIdleMotion(blinkLoop: Boolean = true): IdleMotion {
    val reduced = rememberReducedMotion()
    val clock: State<Float> = if (reduced) remember { mutableFloatStateOf(0f) } else
        rememberInfiniteTransition(label = "garu-pose").animateFloat(
            initialValue = 0f, targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
            label = "clock",
        )
    val blink = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    if (blinkLoop && !reduced) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(Random.nextLong(1800, 4200))
                repeat(if (Random.nextFloat() < 0.25f) 2 else 1) {
                    blink.animateTo(1f, tween(70)); blink.animateTo(0f, tween(110)); delay(90)
                }
            }
        }
    }
    return remember { IdleMotion(clock, blink, hop, reduced) }
}

private suspend fun Animatable<Float, *>.playHop() {
    if (isRunning) return
    snapTo(0f); animateTo(1f, tween(650, easing = LinearEasing)); snapTo(0f)
}

private fun hopLift(p: Float): Float { val x = ((p - 0.15f) / 0.7f).coerceIn(0f, 1f); return 4f * x * (1f - x) }
private fun hopSquash(p: Float): Float = when {
    p <= 0f -> 0f
    p < 0.15f -> sin(PI * p / 0.15).toFloat()
    p > 0.85f -> sin(PI * (p - 0.85f) / 0.15f).toFloat()
    else -> 0f
}

@Composable
private fun Layer(@DrawableRes res: Int, block: GraphicsLayerScope.() -> Unit = {}) {
    Image(painterResource(res), contentDescription = null, modifier = Modifier.fillMaxSize().graphicsLayer(block))
}

@Composable
fun GaruWithFlag(modifier: Modifier = Modifier, tapToHop: Boolean = true) {
    val m = rememberIdleMotion()
    val lookX = remember { Animatable(0f) }
    val lookY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (m.reduced) return@LaunchedEffect
        val eyeSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 260f)
        while (true) {
            delay(Random.nextLong(1600, 3600))
            val center = Random.nextFloat() < 0.4f
            launch { lookX.animateTo(if (center) 0f else Random.nextFloat() * 2f - 1f, eyeSpring) }
            lookY.animateTo(if (center) 0f else Random.nextFloat() * 1.2f - 0.6f, eyeSpring)
        }
    }

    val tap = if (tapToHop) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
        scope.launch { m.hop.playHop() }
    } else Modifier

    Box(modifier.aspectRatio(1f).then(tap).semantics { contentDescription = "Garu membawa bendera Merah Putih" }) {
        Layer(R.drawable.garu_flag_shadow) {
            val lift = hopLift(m.hop.value)
            transformOrigin = TransformOrigin(0.48f, 0.8f)
            scaleX = 1f - 0.25f * lift; scaleY = 1f - 0.25f * lift
            alpha = 1f - 0.4f * lift
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val t = m.clock.value
                val breath = osc(t, 2f)
                val sway = osc(t, 4f)
                val p = m.hop.value
                val squash = hopSquash(p)
                transformOrigin = TransformOrigin(0.53f, 0.83f)
                scaleX = 1f - 0.006f * breath + 0.06f * squash
                scaleY = 1f + 0.014f * breath - 0.08f * squash
                rotationZ = 1.2f * sway
                translationY = -0.1f * hopLift(p) * size.height
            },
        ) {
            Layer(R.drawable.garu_flag_back)
            Layer(R.drawable.garu_flag_eye_left) { blinkEye(m, 0.349f, 0.416f) }
            Layer(R.drawable.garu_flag_pupil_left) { blinkEye(m, 0.349f, 0.416f); look(lookX.value, lookY.value) }
            Layer(R.drawable.garu_flag_eye_right) { blinkEye(m, 0.558f, 0.386f) }
            Layer(R.drawable.garu_flag_pupil_right) { blinkEye(m, 0.558f, 0.386f); look(lookX.value, lookY.value) }
            Layer(R.drawable.garu_flag_beak)
            Layer(R.drawable.garu_flag_cloth) {
                val t = m.clock.value
                transformOrigin = TransformOrigin(0.727f, 0.28f)
                cameraDistance = 14f * density
                rotationY = -14f - 10f * osc(t, 1.6f)
                rotationZ = 2.5f * osc(t, 1.6f, 0.2f)
                scaleY = 1f + 0.03f * osc(t, 0.8f, 0.1f)
            }
            Layer(R.drawable.garu_flag_front)
        }
    }
}

private fun GraphicsLayerScope.blinkEye(m: IdleMotion, cx: Float, cy: Float) {
    transformOrigin = TransformOrigin(cx, cy)
    scaleY = 1f - 0.9f * m.blink.value
}

private fun GraphicsLayerScope.look(x: Float, y: Float) {
    translationX = 0.016f * x * size.width
    translationY = 0.012f * y * size.height
}

@Composable
fun GaruReading(modifier: Modifier = Modifier, tapToHop: Boolean = true) {
    val m = rememberIdleMotion(blinkLoop = false)
    val readX = remember { Animatable(if (m.reduced) 0f else -1f) }
    val readY = remember { Animatable(0f) }
    val nod = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (m.reduced) return@LaunchedEffect
        while (true) {
            for (line in 0 until 3) {
                readY.animateTo(line * 0.6f - 0.3f, tween(160, easing = FastOutSlowInEasing))
                readX.animateTo(1f, tween(1500, easing = LinearEasing))
                readX.animateTo(-1f, tween(170, easing = FastOutSlowInEasing))
                if (Random.nextFloat() < 0.35f) { m.blink.animateTo(1f, tween(70)); m.blink.animateTo(0f, tween(110)) }
            }
            m.blink.animateTo(1f, tween(70)); m.blink.animateTo(0f, tween(110))
            nod.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            nod.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
            delay(Random.nextLong(400, 900))
        }
    }

    val tap = if (tapToHop) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
        scope.launch { m.hop.playHop() }
    } else Modifier

    Box(
        modifier.aspectRatio(1f).then(tap).semantics { contentDescription = "Garu sedang membaca buku" }.graphicsLayer {
            val t = m.clock.value
            val breath = osc(t, 2.666f)
            val p = m.hop.value
            val squash = hopSquash(p)
            transformOrigin = TransformOrigin(0.5f, 0.91f)
            scaleX = 1f - 0.006f * breath + 0.05f * squash
            scaleY = 1f + 0.016f * breath - 0.07f * squash
            rotationZ = 1.6f * nod.value + 0.8f * osc(t, 4f)
            translationY = -0.08f * hopLift(p) * size.height + 0.01f * nod.value * size.height
        },
    ) {
        Layer(R.drawable.garu_read_back)
        Layer(R.drawable.garu_read_eye_left) { blinkEye(m, 0.367f, 0.416f) }
        Layer(R.drawable.garu_read_pupil_left) { blinkEye(m, 0.367f, 0.416f); read(readX.value, readY.value) }
        Layer(R.drawable.garu_read_eye_right) { blinkEye(m, 0.618f, 0.43f) }
        Layer(R.drawable.garu_read_pupil_right) { blinkEye(m, 0.618f, 0.43f); read(readX.value, readY.value) }
        Layer(R.drawable.garu_read_front)
    }
}

private fun GraphicsLayerScope.read(x: Float, y: Float) {
    translationX = 0.018f * x * size.width
    translationY = (0.008f + 0.01f * y) * size.height
}

private fun ringEnvelope(p: Float): Float = if (p <= 0f || p >= 1f) 0f else (sin(PI * p).toFloat() * (1f - p) * 2.6f)

private fun bellAngle(p: Float) = ringEnvelope(p) * (-6f - 4f * sin(2.0 * PI * 3.0 * p).toFloat())
private fun clapperAngle(p: Float) = ringEnvelope((p - 0.05f).coerceAtLeast(0f)) * (-6f - 6f * sin(2.0 * PI * 3.0 * p - 0.9).toFloat())

@Composable
fun GaruWithBell(modifier: Modifier = Modifier, tapToHop: Boolean = true) {
    val m = rememberIdleMotion()
    val ring = remember { Animatable(0f) }
    val lookX = remember { Animatable(0f) }
    val lookY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (m.reduced) return@LaunchedEffect
        delay(450)
        while (true) {
            ring.snapTo(0f)
            ring.animateTo(1f, tween(1100, easing = LinearEasing))
            ring.snapTo(0f)
            delay(Random.nextLong(1800, 3200))
        }
    }
    LaunchedEffect(Unit) {
        if (m.reduced) return@LaunchedEffect
        val eyeSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 260f)
        while (true) {
            delay(Random.nextLong(1600, 3600))
            val center = Random.nextFloat() < 0.4f
            launch { lookX.animateTo(if (center) 0f else Random.nextFloat() * 2f - 1f, eyeSpring) }
            lookY.animateTo(if (center) 0f else Random.nextFloat() * 1.2f - 0.6f, eyeSpring)
        }
    }
    val tap = if (tapToHop) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
        scope.launch { m.hop.playHop() }
    } else Modifier
    val waveColor = NusakaColors.Secondary

    Box(modifier.aspectRatio(1f).then(tap).semantics { contentDescription = "Garu membunyikan lonceng" }) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val t = m.clock.value
                val breath = osc(t, 2f)
                val p = m.hop.value
                val squash = hopSquash(p)
                val excite = ringEnvelope(ring.value)
                transformOrigin = TransformOrigin(0.53f, 0.9f)
                scaleX = 0.88f * (1f - 0.006f * breath + 0.06f * squash)
                scaleY = 0.88f * (1f + 0.014f * breath - 0.08f * squash)
                rotationZ = 1.0f * osc(t, 4f) + 1.5f * excite
                translationY = (-0.1f * hopLift(p) - 0.012f * excite) * size.height
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val p = ring.value
                val e = ringEnvelope(p)
                if (e > 0.02f) {
                    val k = size.width / GaruBellShapes.VIEWPORT
                    val c = Offset(175f * k, 560f * k)
                    for (i in 0 until 2) {
                        val q = ((p * 2.2f) + i * 0.5f) % 1f
                        val r = (210f + 150f * q) * k
                        drawArc(
                            color = waveColor.copy(alpha = (e.coerceAtMost(1f) * (1f - q)).coerceIn(0f, 1f)),
                            startAngle = 196f, sweepAngle = 58f, useCenter = false,
                            topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r),
                            style = Stroke(width = 18f * k, cap = StrokeCap.Round),
                        )
                    }
                }
            }
            GaruBellBody()
            Layer(R.drawable.garu_bell_mid)
            Layer(R.drawable.garu_bell_eye_right) { blinkEye(m, 0.656f, 0.384f) }
            Layer(R.drawable.garu_bell_pupil_right) { blinkEye(m, 0.656f, 0.384f); look(lookX.value, lookY.value) }
            Layer(R.drawable.garu_bell_eye_left) { blinkEye(m, 0.395f, 0.434f) }
            Layer(R.drawable.garu_bell_pupil_left) { blinkEye(m, 0.395f, 0.434f); look(lookX.value, lookY.value) }
            Layer(R.drawable.garu_bell_front)
            val bell: GraphicsLayerScope.() -> Unit = {
                transformOrigin = TransformOrigin(
                    GaruBellShapes.PIVOT_X / GaruBellShapes.VIEWPORT,
                    GaruBellShapes.PIVOT_Y / GaruBellShapes.VIEWPORT,
                )
                rotationZ = bellAngle(ring.value)
            }
            Layer(R.drawable.garu_bell_bell_a, bell)
            Layer(R.drawable.garu_bell_clapper) {
                transformOrigin = TransformOrigin(
                    GaruBellShapes.PIVOT_X / GaruBellShapes.VIEWPORT,
                    GaruBellShapes.PIVOT_Y / GaruBellShapes.VIEWPORT,
                )
                rotationZ = clapperAngle(ring.value)
            }
            Layer(R.drawable.garu_bell_bell_b, bell)
        }
    }
}

@Composable
private fun GaruBellBody() {
    val shapes = remember {
        val bell = Path()
        GaruBellShapes.bellOutline.forEach { bell.addPath(PathParser().parsePathString(it).toPath()) }
        val body = Path().apply {
            addOval(Rect(
                GaruBellShapes.BODY_CX - GaruBellShapes.BODY_RX, GaruBellShapes.BODY_CY - GaruBellShapes.BODY_RY,
                GaruBellShapes.BODY_CX + GaruBellShapes.BODY_RX, GaruBellShapes.BODY_CY + GaruBellShapes.BODY_RY,
            ))
        }
        Triple(Path().apply { op(bell, body, PathOperation.Difference) }, bell, body)
    }
    val (erase, bellOutline, bodyOval) = shapes
    Image(
        painterResource(R.drawable.garu_bell_body), contentDescription = null,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val k = size.width / GaruBellShapes.VIEWPORT
                withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                    drawPath(erase, Color.Black, blendMode = BlendMode.Clear)
                    clipPath(bodyOval, ClipOp.Difference) {
                        drawPath(bellOutline, Color.Black, style = Stroke(width = 3f), blendMode = BlendMode.Clear)
                    }
                }
            },
    )
}

private fun doubleFlap(p: Float): Float = if (p <= 0f || p >= 1f) 0f else {
    val beat = (0.5f - 0.5f * cos(2.0 * PI * 2.0 * p).toFloat())
    beat * sin(PI * p).toFloat()
}

@Composable
fun GaruRelaxed(modifier: Modifier = Modifier, tapToHop: Boolean = true) {
    val m = rememberIdleMotion(blinkLoop = false)
    val flap = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (m.reduced) return@LaunchedEffect
        delay(600)
        while (true) {
            flap.snapTo(0f); flap.animateTo(1f, tween(900, easing = LinearEasing)); flap.snapTo(0f)
            delay(Random.nextLong(2200, 3800))
        }
    }
    val tap = if (tapToHop) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
        scope.launch { m.hop.playHop() }
    } else Modifier

    Box(
        modifier.aspectRatio(1f).then(tap).semantics { contentDescription = "Garu tersenyum tenang" }.graphicsLayer {
            val t = m.clock.value
            val breath = osc(t, 2.666f)
            val p = m.hop.value
            val squash = hopSquash(p)
            transformOrigin = TransformOrigin(0.5f, 0.92f)
            scaleX = 1f - 0.007f * breath + 0.06f * squash
            scaleY = 1f + 0.016f * breath - 0.08f * squash
            rotationZ = 2f * osc(t, 4f)
            translationY = -0.1f * hopLift(p) * size.height
        },
    ) {
        fun wing(): Float {
            val t = m.clock.value
            val idle = 1.5f * (0.5f + 0.5f * osc(t, 2.666f))
            return (idle + 8.5f * doubleFlap(flap.value) + 8f * hopLift(m.hop.value)).coerceIn(-3f, 10f)
        }
        Layer(R.drawable.garu_lupa_torso)
        Layer(R.drawable.garu_lupa_wing_left) { transformOrigin = TransformOrigin(0.27f, 0.60f); rotationZ = wing() }
        Layer(R.drawable.garu_lupa_wing_right) { transformOrigin = TransformOrigin(0.73f, 0.60f); rotationZ = -wing() }
        Layer(R.drawable.garu_lupa_body)
    }
}

private val LetterLid = Color(0xFFFDBB12)
private val LetterLash = Color(0xFF3B3B3B)

@Composable
fun GaruWithLetter(modifier: Modifier = Modifier, tapToHop: Boolean = true) {
    val m = rememberIdleMotion()
    val wave = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (m.reduced) return@LaunchedEffect
        delay(500)
        while (true) {
            wave.snapTo(0f); wave.animateTo(1f, tween(1200, easing = LinearEasing)); wave.snapTo(0f)
            delay(Random.nextLong(1800, 3200))
        }
    }
    val tap = if (tapToHop) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
        scope.launch { m.hop.playHop() }
    } else Modifier

    Box(
        modifier.aspectRatio(1f).then(tap).semantics { contentDescription = "Garu membawa surat" }.graphicsLayer {
            val t = m.clock.value
            val breath = osc(t, 2f)
            val p = m.hop.value
            val squash = hopSquash(p)
            transformOrigin = TransformOrigin(0.5f, 0.92f)
            scaleX = 1f - 0.007f * breath + 0.06f * squash
            scaleY = 1f + 0.015f * breath - 0.08f * squash
            rotationZ = 1.5f * osc(t, 4f)
            translationY = -0.1f * hopLift(p) * size.height
        },
    ) {
        Layer(R.drawable.garu_cek_torso)
        Layer(R.drawable.garu_cek_body)
        Canvas(Modifier.fillMaxSize()) {
            val b = m.blink.value
            if (b > 0.02f) {
                for ((l, tp, r, bt) in listOf(
                    floatArrayOf(0.296f, 0.350f, 0.464f, 0.535f),
                    floatArrayOf(0.526f, 0.319f, 0.660f, 0.498f),
                )) {
                    val g = 0.012f * size.width
                    val oval = Rect(l * size.width - g, tp * size.height - g, r * size.width + g, bt * size.height + g)
                    val eye = Path().apply { addOval(oval) }
                    clipPath(eye) {
                        drawRect(LetterLid, topLeft = Offset(oval.left, oval.top), size = Size(oval.width, oval.height * b))
                    }
                    if (b > 0.6f) {
                        val k = ((b - 0.6f) / 0.4f).coerceIn(0f, 1f)
                        val w = oval.width * 0.62f
                        drawArc(
                            color = LetterLash.copy(alpha = k), startAngle = 20f, sweepAngle = 140f, useCenter = false,
                            topLeft = Offset(oval.center.x - w / 2, oval.center.y - w * 0.45f), size = Size(w, w * 0.6f),
                            style = Stroke(width = 0.016f * size.width, cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }
        Layer(R.drawable.garu_cek_wing_left) {
            transformOrigin = TransformOrigin(0.33f, 0.52f)
            rotationZ = (2f * (0.5f + 0.5f * osc(m.clock.value, 2f)) + 5f * ringEnvelope(wave.value) / 1.0f + 7f * hopLift(m.hop.value))
                .coerceIn(-4f, 8f)
        }
        Layer(R.drawable.garu_cek_arm) {
            transformOrigin = TransformOrigin(0.66f, 0.60f)
            val w = wave.value
            val env = if (w <= 0f || w >= 1f) 0f else sin(PI * w).toFloat()
            rotationZ = (-4f * env + 5f * env * sin(2.0 * PI * 2.0 * w).toFloat() - 4f * hopLift(m.hop.value)).coerceIn(-7f, 6f)
        }
    }
}
