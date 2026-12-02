package com.nusaka.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import com.nusaka.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class GaruAction(val durationMs: Int) {
    Happy(1100),
    Sad(1600),
    Wave(1900),
    Jump(700),
}

@Stable
class GaruController {
    internal var event by mutableStateOf<Pair<GaruAction, Long>?>(null)
        private set

    var talking by mutableStateOf(false)

    fun play(action: GaruAction) {
        event = action to System.nanoTime()
    }
}

@Composable
fun rememberGaruController(): GaruController = remember { GaruController() }

@Composable
fun GaruAnimated(
    modifier: Modifier = Modifier,
    controller: GaruController = rememberGaruController(),
    playOnStart: GaruAction? = null,
    tapAction: GaruAction? = GaruAction.Jump,
) {
    val reduced = rememberReducedMotion()
    val clock = if (reduced) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "garu").animateFloat(
            initialValue = 0f, targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
            label = "clock",
        )
    }

    val idleIn = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) idleIn.snapTo(1f)
        else idleIn.animateTo(1f, tween(900, delayMillis = 100, easing = FastOutSlowInEasing))
    }

    val blink = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) { blink.snapTo(0f); return@LaunchedEffect }
        while (true) {
            delay(Random.nextLong(1800, 4200))
            repeat(if (Random.nextFloat() < 0.25f) 2 else 1) {
                blink.animateTo(1f, tween(70))
                blink.animateTo(0f, tween(110))
                delay(90)
            }
        }
    }

    val lookX = remember { Animatable(0f) }
    val lookY = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) { lookX.snapTo(0f); lookY.snapTo(0f); return@LaunchedEffect }
        val eyeSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 260f)
        while (true) {
            delay(Random.nextLong(1400, 3400))
            val center = Random.nextFloat() < 0.4f
            val tx = if (center) 0f else Random.nextFloat() * 2f - 1f
            val ty = if (center) 0f else Random.nextFloat() * 1.2f - 0.6f
            launch { lookX.animateTo(tx, eyeSpring) }
            lookY.animateTo(ty, eyeSpring)
        }
    }

    val progress = remember { Animatable(1f) }
    val weight = remember { Animatable(0f) }
    var current by remember { mutableStateOf<GaruAction?>(null) }
    LaunchedEffect(reduced) {
        if (!reduced) playOnStart?.let { delay(350); controller.play(it) }
    }
    LaunchedEffect(controller.event, reduced) {
        if (reduced) return@LaunchedEffect
        val (action, _) = controller.event ?: return@LaunchedEffect
        if (current != null) weight.animateTo(0f, tween(140))
        current = action
        progress.snapTo(0f)
        weight.snapTo(1f)
        progress.animateTo(1f, tween(action.durationMs, easing = LinearEasing))
        current = null
        weight.snapTo(0f)
    }

    val pose = remember(controller) {
        derivedStateOf {
            computePose(
                t = clock.value, idle = idleIn.value, blink = blink.value, lookX = lookX.value, lookY = lookY.value,
                action = current, p = progress.value, w = weight.value, talking = controller.talking,
            )
        }
    }

    val click = if (tapAction != null) {
        Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { controller.play(tapAction) }
    } else Modifier

    Box(
        modifier
            .aspectRatio(1f)
            .then(click)
            .graphicsLayer {
                val s = pose.value
                transformOrigin = TransformOrigin(0.5f, 0.92f)
                scaleX = s.bodyScaleX
                scaleY = s.bodyScaleY
                rotationZ = s.bodyTilt
                translationY = s.bodyLift * size.height
            },
    ) {
        GaruTorsoPatches()
        Part(R.drawable.garu_part_wing_left) {
            transformOrigin = TransformOrigin(0.30f, 0.60f)
            rotationZ = pose.value.wingLeft
        }
        Part(R.drawable.garu_part_wing_right) {
            val s = pose.value
            transformOrigin = TransformOrigin(0.78f, 0.55f)
            rotationZ = s.wingRight
            translationX = s.wingRightX * size.width
            translationY = s.wingRightY * size.height
        }
        GaruBody()
        Part(R.drawable.garu_part_crest) {
            val s = pose.value
            transformOrigin = TransformOrigin(0.50f, 0.30f)
            rotationZ = s.crestTilt
            scaleY = s.crestScale
        }
        Part(R.drawable.garu_part_mouth_outer) { face(pose.value); mouth(pose.value) }
        Part(R.drawable.garu_part_mouth_inner) { face(pose.value); mouth(pose.value) }
        Part(R.drawable.garu_part_eye_left) { face(pose.value); eye(pose.value, 0.395f, 0.44f) }
        Part(R.drawable.garu_part_pupil_left) { face(pose.value); eye(pose.value, 0.395f, 0.44f); pupil(pose.value) }
        Part(R.drawable.garu_part_eye_right) { face(pose.value); eye(pose.value, 0.655f, 0.385f) }
        Part(R.drawable.garu_part_pupil_right) { face(pose.value); eye(pose.value, 0.655f, 0.385f); pupil(pose.value) }
        Part(R.drawable.garu_part_beak) { face(pose.value); translationX += pose.value.beakExtraX * size.width }
        Part(R.drawable.garu_part_feet)
    }
}

private class Pose(
    val bodyScaleX: Float, val bodyScaleY: Float, val bodyTilt: Float, val bodyLift: Float,
    val wingLeft: Float, val wingRight: Float, val wingRightX: Float, val wingRightY: Float,
    val crestTilt: Float, val crestScale: Float,
    val faceX: Float, val faceY: Float,
    val pupilX: Float, val pupilY: Float,
    val eyeOpen: Float,
    val mouthScaleY: Float, val mouthScaleX: Float,
    val beakExtraX: Float,
)

private fun smooth(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun env(p: Float, a: Float, b: Float, c: Float, d: Float) = smooth(a, b, p) * (1f - smooth(c, d, p))

private fun osc(t: Float, periodS: Float, phase: Float = 0f) = sin(2.0 * PI * (t / periodS + phase)).toFloat()

private fun computePose(
    t: Float, idle: Float, blink: Float, lookX: Float, lookY: Float,
    action: GaruAction?, p: Float, w: Float, talking: Boolean,
): Pose {
    val breath = 0.5f + (osc(t, 2f) * 0.5f) * idle
    val sway = osc(t, 4f) * idle
    val crestLag = osc(t, 4f, -0.12f)

    fun on(a: GaruAction) = if (action == a) w else 0f
    val happyW = on(GaruAction.Happy)
    val jumpW = on(GaruAction.Jump)
    val sadW = on(GaruAction.Sad)
    val waveW = on(GaruAction.Wave)

    val hAntic = env(p, 0.00f, 0.10f, 0.12f, 0.20f) * happyW
    val hX = ((p - 0.18f) / 0.60f).coerceIn(0f, 1f)
    val hHop = 4f * hX * (1f - hX) * happyW
    val hStretch = env(p, 0.18f, 0.28f, 0.40f, 0.55f) * happyW
    val hLand = env(p, 0.76f, 0.82f, 0.86f, 0.98f) * happyW
    val hFace = env(p, 0.05f, 0.15f, 0.85f, 1.00f) * happyW
    val hFlap = (0.5f + 0.5f * sin(2 * PI * p * 4).toFloat()) * env(p, 0.15f, 0.25f, 0.72f, 0.88f) * happyW

    val jAntic = env(p, 0.00f, 0.12f, 0.14f, 0.25f) * jumpW
    val jX = ((p - 0.22f) / 0.55f).coerceIn(0f, 1f)
    val jHop = 4f * jX * (1f - jX) * jumpW
    val jLand = env(p, 0.74f, 0.82f, 0.86f, 1.00f) * jumpW
    val jFace = env(p, 0.10f, 0.20f, 0.80f, 1.00f) * jumpW

    val sad = env(p, 0.00f, 0.22f, 0.75f, 1.00f) * sadW
    val sadShake = sin(2 * PI * p * 3).toFloat() * env(p, 0.25f, 0.35f, 0.55f, 0.70f) * sadW

    val wv = env(p, 0.00f, 0.18f, 0.78f, 1.00f) * waveW
    val waggle = sin(2 * PI * p * 2.5f).toFloat() * env(p, 0.15f, 0.25f, 0.72f, 0.88f) * waveW

    val talk = if (talking) (osc(t, 0.2f) * 0.5f + 0.5f) * (0.6f + 0.4f * (osc(t, 8f / 23f) * 0.5f + 0.5f)) else 0f
    val talkBob = if (talking) osc(t, 0.4f) else 0f

    val antic = hAntic + jAntic * 0.7f
    val land = hLand + jLand * 0.7f
    val squint = (hFace + jFace * 0.6f).coerceAtMost(1f)
    val calm = 1f - sad

    return Pose(
        bodyScaleX = 1f - 0.010f * (breath - 0.5f) + 0.09f * antic - 0.05f * hStretch + 0.09f * land + 0.03f * sad,
        bodyScaleY = 1f + 0.022f * (breath - 0.5f) - 0.13f * antic + 0.09f * hStretch - 0.11f * land - 0.07f * sad,
        bodyTilt = 1.6f * sway + 4f * wv + 2f * waggle - 4f * sad + 3f * sadShake + 1.2f * talkBob,
        bodyLift = -(0.20f * hHop + 0.09f * jHop) + 0.015f * sad,
        wingLeft = 6f * (breath - 0.5f) + 28f * hFlap - 10f * sad + 6f * antic,
        wingRight = -6f * (breath - 0.5f) - 28f * hFlap + 10f * sad - 6f * antic - 22f * wv - 12f * waggle,
        wingRightX = 0.04f * wv,
        wingRightY = -0.03f * wv,
        crestTilt = 0f,
        crestScale = 1f,
        faceX = 0f,
        faceY = 0f,
        pupilX = 0.014f * lookX * calm * (1f - squint),
        pupilY = 0.010f * lookY * calm + 0.018f * sad,
        eyeOpen = (1f - 0.92f * blink) * (1f - 0.45f * squint - 0.38f * sad - 0.22f * wv),
        mouthScaleY = 1f + 0.28f * squint + 0.12f * wv - 0.45f * sad - 0.5f * talk,
        mouthScaleX = 1f + 0.06f * squint - 0.12f * sad,
        beakExtraX = 0f,
    )
}

private fun GraphicsLayerScope.face(s: Pose) {
    translationX = s.faceX * size.width
    translationY = s.faceY * size.height
}

private fun GraphicsLayerScope.mouth(s: Pose) {
    transformOrigin = TransformOrigin(0.55f, 0.56f)
    scaleY = s.mouthScaleY
    scaleX = s.mouthScaleX
}

private fun GraphicsLayerScope.eye(s: Pose, cx: Float, cy: Float) {
    transformOrigin = TransformOrigin(cx, cy)
    scaleY = s.eyeOpen
}

private fun GraphicsLayerScope.pupil(s: Pose) {
    translationX += s.pupilX * size.width
    translationY += s.pupilY * size.height
}

private val GaruYellow = Color(0xFFFDC129)

@Composable
private fun GaruBody() {
    val cuts = remember { GaruShapes.wingCutPaths.map { PathParser().parsePathString(it).toPath() } }
    Image(
        painter = painterResource(R.drawable.garu_part_body),
        contentDescription = null,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val k = size.width / GaruShapes.VIEWPORT
                withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                    cuts.forEach { path ->
                        drawPath(path, Color.Black, blendMode = BlendMode.Clear)
                        drawPath(path, Color.Black, style = Stroke(width = 1.5f), blendMode = BlendMode.Clear)
                    }
                }
            },
    )
}

@Composable
private fun GaruTorsoPatches() {
    Spacer(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val k = size.width / GaruShapes.VIEWPORT
                withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                    drawPath(GaruShapes.torsoRight, GaruYellow)
                    drawPath(GaruShapes.torsoLeft, GaruYellow)
                }
            },
    )
}

@Composable
private fun Part(res: Int, transform: GraphicsLayerScope.() -> Unit = {}) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier.fillMaxSize().graphicsLayer(transform),
    )
}
