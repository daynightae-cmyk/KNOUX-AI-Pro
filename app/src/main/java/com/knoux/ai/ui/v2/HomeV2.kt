package com.knoux.ai.ui.v2

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.knoux.ai.R
import com.knoux.ai.ui.components.rememberMotionEnabled

/*
 * KNOUX AI PRO — Home, rebuilt 1:1 to the owner's approved reference
 * (KNOUX_AI_PRO_HOME_APPROVED.png, 941×1672). Presentation only:
 * every metric comes from DeviceFacts (real Android APIs), every card
 * navigates to its existing functional destination. Geometry is derived
 * from the reference artboard and expressed in dp so it scales with the
 * window instead of hardcoding device pixels.
 */

// Reference palette samples (see GEOMETRY.md in the QA evidence pack).
private val RefSkyTop = Color(0xFF01031B)
private val RefSkyMid = Color(0xFF0A0630)
private val RefSkyBase = Color(0xFF12082E)
// Card glass: deep navy core (#090F37 sampled mid-card) with a violet-lit
// top facet (#1B1D51) — not a flat purple slab.
private val RefCardFillTop = Color(0xFF1E1B55)
private val RefCardFillBottom = Color(0xFF070A22)
private val RefPanelFill = Color(0xFF101243)
internal val RefGold = Color(0xFFFFC857)
internal val RefGoldBright = Color(0xFFFFE9A8)

/**
 * One service tile in the approved RTL grid.
 *
 * Recovered from the original donor build installed on the itel
 * (com.knoux.ai.debug · 1.0.0-debug). The artwork is the ORIGINAL donor
 * icon set — every raster below is byte-identical to the extracted donor
 * APK — and every route points at the modern, real service screen.
 *
 * [goldEdge] marks the ecosystem row (Google / Microsoft / cloud / backup /
 * developer): those tiles are integrations, and the gold edge keeps them
 * visually distinct from the core device services.
 */
private data class RefTile(
    val title: String,
    val route: String,
    @DrawableRes val art: Int,
    val accent: Color,
    val glyph: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val goldEdge: Boolean = false,
)

/** Row 1 — right → left, exactly as the donor artboard reads. */
private val refTileRowOne = listOf(
    RefTile("الملفات المكررة", "duplicates", R.drawable.knoux_home_icon_duplicate, V2Cyan),
    RefTile("بقايا التطبيقات", "residue", R.drawable.knoux_svc_residue, V2Pink),
    RefTile("فحص الخصوصية", "privacy", R.drawable.knoux_home_icon_privacy, V2Violet),
    RefTile("مدير التطبيقات", "appmanager", R.drawable.knoux_svc_apps, V2Cyan),
    RefTile("توفير البطارية", "battery", R.drawable.knoux_home_icon_battery, V2Amber),
)

/** Row 2 — right → left, exactly as the donor artboard reads. */
private val refTileRowTwo = listOf(
    RefTile("التنظيف الذكي", "smartclean", R.drawable.knoux_home_icon_clean, V2Violet),
    RefTile("تحليل التخزين", "storage", R.drawable.knoux_home_icon_storage, V2Cyan),
    RefTile("الفحص العميق", "deepscan", R.drawable.knoux_svc_deepscan, V2Pink),
    RefTile("التقارير الذكية", "reports", 0, V2Violet, Icons.Rounded.BarChart),
    RefTile("تحسين الذكاء", "ai", R.drawable.knoux_home_icon_ai, V2Cyan),
)

/**
 * Row 3 — the ecosystem row.
 *
 * Home is the front door of the whole app: every service section must be
 * reachable from it, including Google, Microsoft, the cloud/mail tools, the
 * backup centre and the developer studio.
 */
private val refTileRowThree = listOf(
    RefTile("مركز Google", "google-storage", R.drawable.knoux_google_g, RefGold, goldEdge = true),
    RefTile("مركز Microsoft", "microsoft-storage", R.drawable.knoux_microsoft_mark, RefGold, goldEdge = true),
    RefTile("البريد والسحابة", "cloud-cleaner", R.drawable.knoux_refcard_cloud, V2Cyan, goldEdge = true),
    RefTile("النسخ الاحتياطي", "backup-restore", 0, V2Green, Icons.Rounded.SettingsBackupRestore, goldEdge = true),
    RefTile("استوديو المطور", "developer-studio", R.drawable.knoux_refcard_developer, V2Violet, goldEdge = true),
)

@Composable
internal fun V2HomeScreen(
    onNavigate: (String) -> Unit,
    onMenu: () -> Unit,
    onPro: () -> Unit,
    onProfile: () -> Unit,
    onNotifications: () -> Unit,
    deepScanState: DeepScanUiState,
    onDeepScan: () -> Unit,
) {
    val facts = rememberDeviceFacts()
    // The approved Home is night-lit cosmic art: like splash/auth it keeps
    // its full night world even when the shell behind it is porcelain day.
    // The composition is pinned LTR exactly like the approved artboard:
    // stag RIGHT, glass panel + gauge LEFT, laurels in their drawn sides.
    // Arabic strings keep their own RTL shaping and explicit alignments.
    CompositionLocalProvider(
        LocalDayMode provides false,
        LocalKnouxOnDark provides true,
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
    Box(Modifier.fillMaxSize()) {
        RefHomeBackground()
        // Official stag, free-floating upper right — the recovered donor
        // artwork (knoux_stag_home.png), not a generic illustration.
        val motion = rememberMotionEnabled()
        val breath = rememberInfiniteTransition(label = "refStag")
        val stagFloat by breath.animateFloat(
            initialValue = 0f,
            targetValue = if (motion) -4f else 0f,
            animationSpec = infiniteRepeatable(tween(4600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "stagFloat",
        )
        Image(
            painter = painterResource(R.drawable.knoux_stag_home),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                // Recovered donor placement: the stag owns the RIGHT third and
                // its antlers rise into the header band, but the head never
                // reaches the centred wordmark — the title stays readable.
                .offset(x = 4.dp, y = 44.dp)
                .size(width = 152.dp, height = 190.dp)
                .graphicsLayer {
                    // Official asset already faces left (toward the panel),
                    // exactly like the approved art — no mirroring.
                    translationY = stagFloat.dp.toPx()
                    alpha = .97f
                },
        )
        // Grounded stag: a faceted low-poly rocky outcrop drawn OVER the hoof
        // tips so the stag stands ON believable terrain (owner: «كأنه واقف بين
        // أرض»). Hoof line ≈ status inset (~26dp) + 44dp offset + 190dp ≈ 260dp;
        // the lit ridge meets it ~255dp so only the hoof tips tuck behind.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ridge = 272.dp.toPx()
            // cyan ground glow pooling beneath the outcrop
            drawCircle(
                Brush.radialGradient(listOf(V2Cyan.withAlpha(.22f), Color(0xFF7A2DFF).withAlpha(.14f), Color.Transparent), center = Offset(w * .82f, ridge + 14.dp.toPx()), radius = w * .40f),
                radius = w * .40f, center = Offset(w * .82f, ridge + 14.dp.toPx()),
            )
            // Jagged top ridge (left→right). Peaks sit just under the hooves.
            val top = listOf(.50f to 262f, .58f to 251f, .66f to 257f, .74f to 247f, .82f to 253f, .90f to 245f, 1f to 251f)
            fun ridgePath() = Path().apply {
                moveTo(w * top[0].first, top[0].second.dp.toPx())
                top.drop(1).forEach { (px, dy) -> lineTo(w * px, dy.dp.toPx()) }
            }
            // Rock body: dark indigo mass fading into the night below.
            val body = ridgePath().apply {
                lineTo(w, ridge + 74.dp.toPx()); lineTo(w * .50f, ridge + 74.dp.toPx()); close()
            }
            drawPath(body, Brush.verticalGradient(listOf(Color(0xFF33176B), Color(0xFF1A0C44), Color(0xFF0B0626).withAlpha(.55f), Color.Transparent), startY = ridge - 6.dp.toPx(), endY = ridge + 74.dp.toPx()))
            // Lit top plane (the surface the stag stands on) — a thin cyan-lit
            // band just below the ridge to read as a real ground plane.
            val plane = ridgePath().apply {
                lineTo(w, ridge + 12.dp.toPx())
                listOf(.90f to 235f, .82f to 243f, .74f to 237f, .66f to 247f, .58f to 241f, .50f to 252f).forEach { (px, dy) -> lineTo(w * px, dy.dp.toPx()) }
                close()
            }
            drawPath(plane, Brush.verticalGradient(listOf(Color(0xFF4A2590), Color(0xFF2A1157)), startY = ridge - 4.dp.toPx(), endY = ridge + 14.dp.toPx()))
            // Low-poly facet seams on the front face for a believable rock.
            val seams = listOf(
                listOf(.58f to 251f, .62f to 292f),
                listOf(.74f to 247f, .70f to 296f),
                listOf(.82f to 253f, .86f to 294f),
                listOf(.90f to 245f, .94f to 290f),
            )
            seams.forEach { seg ->
                val p = Path().apply {
                    moveTo(w * seg[0].first, seg[0].second.dp.toPx())
                    lineTo(w * seg[1].first, seg[1].second.dp.toPx())
                }
                drawPath(p, Color(0xFF4DD9FF).withAlpha(.22f), style = Stroke(1.dp.toPx()))
            }
            // Contact shadow ON the ground plane under the hooves.
            drawOval(
                Color.Black.withAlpha(.5f),
                topLeft = Offset(w * .66f, ridge + 2.dp.toPx()),
                size = Size(w * .30f, 6.dp.toPx()),
            )
            // Cyan-lit ridge crest (the glowing edge in the reference).
            drawPath(ridgePath(), Brush.horizontalGradient(listOf(Color.Transparent, V2Cyan.withAlpha(.7f), Color(0xFF4DD9FF).withAlpha(.9f))), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
        }
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp),
        ) {
            item { RefHomeHeader(onMenu, onProfile, onNotifications, onPro) }
            item { RefHomeIdentity() }
            item { Spacer(Modifier.height(4.dp)) }
            item {
                // Recovered donor composition: the health glass panel spans the
                // FULL width and the stag owns the right third behind it.
                RefMetricsPanel(facts, Modifier.fillMaxWidth())
            }
            item {
                RefHomeScanStage(
                    state = deepScanState,
                    onScan = onDeepScan,
                    onInsights = { onNavigate("ai") },
                    onProtection = { onNavigate("privacy") },
                )
            }
            item { RefServiceGrid(onNavigate) }
            item { Spacer(Modifier.height(8.dp)) }
            item { RefProBanner(onPro) }
        }
    }
    }
}

/* ------------------------------------------------------------------ *
 * Shared live-read notice (used by the section hubs).
 * ------------------------------------------------------------------ */

@Composable
internal fun LiveReadNotice() {
    V2LuxurySurface(
        Modifier.fillMaxWidth(),
        radius = 16.dp,
        accent = V2Green,
        borderAlpha = .30f,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Verified, null, tint = V2Green, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                KText("قراءة حقيقية من هذا الجهاز", size = 11.sp, weight = FontWeight.Bold, color = V2Green)
                Spacer(Modifier.height(1.dp))
                KText(
                    "كل الأرقام أعلاه من مصادر Android المتاحة على هاتفك، ولا يتم رفع أي بيانات.",
                    size = 9.5.sp,
                    lineHeight = 13.sp,
                    color = V2Soft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ *
 * Background — cosmic midnight, mountains, stars (reference region 1)
 * ------------------------------------------------------------------ */

@Composable
internal fun RefHomeBackground() {
    // Living night world, matching the approved art: aurora ribbons drift,
    // stars twinkle, the stag nebula breathes. One infinite transition drives
    // everything; reduced motion freezes the scene at its base phase.
    val motion = rememberMotionEnabled()
    val ambient = rememberInfiniteTransition(label = "refAmbient")
    val aurora by ambient.animateFloat(
        initialValue = 0f,
        targetValue = if (motion) 1f else 0f,
        animationSpec = infiniteRepeatable(tween(16000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auroraDrift",
    )
    val twinkle by ambient.animateFloat(
        initialValue = .55f,
        targetValue = if (motion) 1f else .8f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "starTwinkle",
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.verticalGradient(
                0f to RefSkyTop,
                .28f to RefSkyMid,
                .55f to RefSkyBase,
                .80f to Color(0xFF170A38),
                1f to Color(0xFF1E0D41),
            )
        )
        // Aurora ribbons sweeping the upper sky (drift with `aurora`).
        val drift = (aurora - .5f) * w * .10f
        val ribbonA = Path().apply {
            moveTo(-w * .1f + drift, h * .10f)
            cubicTo(w * .25f + drift, h * .02f, w * .55f + drift, h * .16f, w * 1.1f + drift, h * .05f)
        }
        drawPath(ribbonA, Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF7A2DFF).withAlpha(.22f), V2Pink.withAlpha(.16f), Color.Transparent)), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
        val ribbonB = Path().apply {
            moveTo(-w * .1f - drift, h * .20f)
            cubicTo(w * .30f - drift, h * .12f, w * .60f - drift, h * .26f, w * 1.1f - drift, h * .14f)
        }
        drawPath(ribbonB, Brush.horizontalGradient(listOf(Color.Transparent, V2Cyan.withAlpha(.10f), Color(0xFF7A2DFF).withAlpha(.18f), Color.Transparent)), style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
        // Violet nebula behind the stag (upper right) and magenta wash left.
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF7A2DFF).withAlpha(.34f + .06f * twinkle), Color.Transparent), center = Offset(w * .86f, h * .16f), radius = w * .62f),
            radius = w * .62f, center = Offset(w * .86f, h * .16f),
        )
        drawCircle(
            Brush.radialGradient(listOf(V2Pink.withAlpha(.20f), Color.Transparent), center = Offset(w * .02f, h * .26f), radius = w * .55f),
            radius = w * .55f, center = Offset(w * .02f, h * .26f),
        )
        drawCircle(
            Brush.radialGradient(listOf(V2Cyan.withAlpha(.10f), Color.Transparent), center = Offset(w * .5f, h * .42f), radius = w * .5f),
            radius = w * .5f, center = Offset(w * .5f, h * .42f),
        )
        // Left glowing mountain massif (reference: lit violet ridges).
        val leftFarPts = listOf(0f to .115f, .09f to .150f, .17f to .125f, .26f to .185f, .34f to .160f, .42f to .225f)
        val leftFar = Path().apply {
            moveTo(0f, h * .115f)
            leftFarPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
            lineTo(w * .42f, h * .34f); lineTo(0f, h * .34f); close()
        }
        drawPath(leftFar, Brush.verticalGradient(listOf(Color(0xFF8A3FFF).withAlpha(.50f), Color(0xFF54268D).withAlpha(.30f), Color.Transparent), startY = h * .11f, endY = h * .34f))
        val leftFarRidge = Path().apply {
            moveTo(0f, h * .115f)
            leftFarPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
        }
        drawPath(leftFarRidge, Brush.horizontalGradient(listOf(Color(0xFFB46BFF).withAlpha(.55f), Color.Transparent)), style = Stroke(1.4.dp.toPx()))
        val leftNearPts = listOf(0f to .205f, .11f to .245f, .20f to .215f, .31f to .285f, .38f to .26f, .46f to .33f)
        val leftNear = Path().apply {
            moveTo(0f, h * .205f)
            leftNearPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
            lineTo(w * .46f, h * .46f); lineTo(0f, h * .46f); close()
        }
        drawPath(leftNear, Brush.verticalGradient(listOf(Color(0xFF2A1157).withAlpha(.95f), Color(0xFF12082E).withAlpha(.75f), Color.Transparent), startY = h * .20f, endY = h * .46f))
        val leftNearRidge = Path().apply {
            moveTo(0f, h * .205f)
            leftNearPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
        }
        drawPath(leftNearRidge, Brush.horizontalGradient(listOf(V2Pink.withAlpha(.40f), Color.Transparent)), style = Stroke(1.1.dp.toPx()))
        // Right massif under the stag: dark peaks, cyan-lit edges. Kept in the
        // stag zone (ends ~213dp) so no ridges stray beside the orb.
        val rightFarPts = listOf(1f to .19f, .90f to .225f, .80f to .20f, .70f to .25f, .62f to .23f, .56f to .27f)
        val rightFar = Path().apply {
            moveTo(w, h * .19f)
            rightFarPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
            lineTo(w * .56f, h * .34f); lineTo(w, h * .34f); close()
        }
        drawPath(rightFar, Brush.verticalGradient(listOf(Color(0xFF3A1B6E).withAlpha(.85f), Color(0xFF150A38).withAlpha(.7f), Color.Transparent), startY = h * .19f, endY = h * .34f))
        val rightFarRidge = Path().apply {
            moveTo(w, h * .19f)
            rightFarPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
        }
        drawPath(rightFarRidge, Brush.horizontalGradient(listOf(Color.Transparent, V2Cyan.withAlpha(.45f))), style = Stroke(1.3.dp.toPx()))
        val rightNearPts = listOf(1f to .26f, .88f to .295f, .78f to .27f, .68f to .32f, .60f to .30f, .54f to .35f)
        val rightNear = Path().apply {
            moveTo(w, h * .26f)
            rightNearPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
            lineTo(w * .54f, h * .40f); lineTo(w, h * .40f); close()
        }
        drawPath(rightNear, Brush.verticalGradient(listOf(Color(0xFF1B0D45).withAlpha(.95f), Color(0xFF0B0626).withAlpha(.8f), Color.Transparent), startY = h * .26f, endY = h * .40f))
        val rightNearRidge = Path().apply {
            moveTo(w, h * .26f)
            rightNearPts.drop(1).forEach { (px, py) -> lineTo(w * px, h * py) }
        }
        drawPath(rightNearRidge, Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF4DD9FF).withAlpha(.35f))), style = Stroke(1.dp.toPx()))
        // Low horizon glow behind the service grid.
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF54268D).withAlpha(.28f), Color.Transparent), center = Offset(w * .5f, h * .78f), radius = w * .75f),
            radius = w * .75f, center = Offset(w * .5f, h * .78f),
        )
        // Deterministic starfield (no randomness per frame), twinkling.
        for (i in 0 until 90) {
            val x = ((i * 137.508) % 360.0) / 360.0 * w
            val y = (((i * 89.73) % 100.0) / 100.0) * h * .55f
            val r = if (i % 9 == 0) 1.5.dp.toPx() else .8.dp.toPx()
            val base = if (i % 5 == 0) .85f else .40f
            val phase = .70f + .30f * (((i * 37) % 10) / 10f)
            drawCircle(Color.White.withAlpha((base * twinkle * phase).coerceIn(0f, 1f)), radius = r, center = Offset(x.toFloat(), y.toFloat()))
        }
    }
}

/* ------------------------------------------------------------------ *
 * Small circular header button — 34dp touch target inside a compact disc,
 * pinned to the status-bar edge. Shared visual with SectionHubRefV2.
 * ------------------------------------------------------------------ */

@Composable
private fun RefHeaderCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    RefCircleButton(icon, desc, onClick)
}

/* ------------------------------------------------------------------ *
 * Header — matched to the approved 941×1672 artboard:
 *   • Three small circular header buttons pinned to the status-bar edge
 *     (profile left, notifications center-left, hamburger right).
 *   • Center: wide "KNOUX AI PRO" wordmark with gold PRO badge on its right.
 *   • No text pills, no duplicated menus.
 * ------------------------------------------------------------------ */

@Composable
private fun RefHomeHeader(
    onMenu: () -> Unit,
    onProfile: () -> Unit,
    onNotifications: () -> Unit,
    onPro: () -> Unit,
) {
    // The parent LazyColumn already applies the status-bar inset. Keeping the
    // inset in one place prevents the logo from drifting down on tall phones.
    V2TopBar(
        mode = V2TopMode.HOME,
        onMenu = onMenu,
        onProfile = onProfile,
        onNotifications = onNotifications,
        onPro = onPro,
    )
}

/* ------------------------------------------------------------------ *
 * Identity — metallic KNOUX AI PRO, laurels, Arabic headline + capabilities
 * ------------------------------------------------------------------ */

@Composable
private fun RefHomeIdentity() {
    // Recovered donor hero: one large metallic "KNOUX AI" wordmark with the
    // gold "Pro" word beside it, then a single Arabic capability line.
    Column(
        Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Ltr,
            LocalKnouxOnDark provides true,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "KNOUX AI",
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.verticalGradient(
                            listOf(Color.White, Color(0xFFE6E0F5), Color(0xFFB9ACD8)),
                        ),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        letterSpacing = .8.sp,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Pro",
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.verticalGradient(listOf(RefGoldBright, RefGold, Color(0xFFD99A2B))),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        CompositionLocalProvider(LocalKnouxOnDark provides true) {
            KText(
                "تنظيف ذكي · فحص أعمق · حماية أوضح",
                size = 11.sp,
                color = V2Soft,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun RefLaurel(mirror: Boolean, modifier: Modifier = Modifier, w: androidx.compose.ui.unit.Dp = 18.dp, h: androidx.compose.ui.unit.Dp = 32.dp) {
    // Reference laurel: a curved golden branch with paired pointed leaves,
    // convex side facing the headline. Left branch drawn; right mirrored.
    Canvas(modifier.size(width = w, height = h).graphicsLayer { scaleX = if (mirror) -1f else 1f }) {
        val stem = Path().apply {
            moveTo(size.width * .82f, size.height * .02f)
            cubicTo(size.width * .22f, size.height * .30f, size.width * .18f, size.height * .66f, size.width * .62f, size.height * .98f)
        }
        drawPath(stem, Brush.verticalGradient(listOf(RefGoldBright, RefGold, Color(0xFFB87A1E))), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
        for (index in 0 until 6) {
            val t = .12f + index * .145f
            // point on the stem curve (approximate)
            val sx = size.width * (.82f - .55f * t)
            val sy = size.height * t
            val leaf = Path().apply {
                moveTo(sx, sy)
                cubicTo(sx - size.width * .42f, sy - size.height * .10f, sx - size.width * .50f, sy + size.height * .02f, sx - size.width * .06f, sy + size.height * .10f)
                cubicTo(sx - size.width * .20f, sy + size.height * .04f, sx - size.width * .10f, sy + size.height * .01f, sx, sy)
                close()
            }
            drawPath(leaf, Brush.linearGradient(listOf(RefGoldBright, RefGold, Color(0xFFD99A2B))))
        }
    }
}

/* ------------------------------------------------------------------ *
 * Metrics panel — real storage / RAM / battery + computed health gauge
 * ------------------------------------------------------------------ */

@Composable
private fun RefMetricsPanel(facts: DeviceFacts, modifier: Modifier = Modifier) {
    val ram = facts.ram
    val storage = facts.storage
    val battery = facts.battery
    // Only a measured snapshot may claim a health score. The donor shipped a
    // hardcoded 92%; here the ring shows the real DeviceFacts estimate and
    // stays empty (—) until this device actually reported.
    val live = facts.isLive
    Box(
        modifier
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(RefPanelFill.withAlpha(.94f), Color(0xFF0A0C33).withAlpha(.92f))))
            .border(
                1.4.dp,
                Brush.linearGradient(listOf(Color(0xFF3D55E0), V2Violet.withAlpha(.8f), V2Cyan.withAlpha(.7f), Color(0xFF3D55E0))),
                RoundedCornerShape(22.dp),
            )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Recovered donor anatomy: the health ring sits on the LEFT and
            // the three live metric rows fill the RIGHT two thirds.
            RefHealthGauge(
                percent = if (live) facts.healthEstimate else 0,
                modifier = Modifier.size(94.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.width(1.dp).height(76.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, V2Cyan.withAlpha(.45f), Color.Transparent)))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                RefMetricRow(
                    icon = Icons.Rounded.Storage,
                    tint = V2Cyan,
                    label = "التخزين",
                    value = if (storage.isMeasured) {
                        "${formatBytes(storage.usedBytes)} / ${formatBytes(storage.totalBytes)}"
                    } else {
                        "جاري القراءة"
                    },
                    progress = storage.usedFraction,
                    bar = listOf(V2Cyan, V2Blue),
                )
                RefMetricRow(
                    icon = Icons.Rounded.Memory,
                    tint = V2Violet,
                    label = "الذاكرة",
                    value = if (ram.totalBytes > 0L) {
                        "${formatBytes(ram.usedBytes)} / ${formatBytes(ram.totalBytes)}"
                    } else {
                        "غير متاح"
                    },
                    progress = ram.usedFraction,
                    bar = listOf(V2Violet, V2Cyan),
                )
                RefMetricRow(
                    icon = Icons.Rounded.Bolt,
                    tint = V2Green,
                    label = "البطارية",
                    value = battery.levelPercent?.let { "$it%" } ?: "غير متاح",
                    progress = (battery.levelPercent ?: 0) / 100f,
                    bar = listOf(V2Green, V2Cyan),
                )
            }
        }
    }
}

@Composable
private fun RefMetricRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String,
    progress: Float,
    bar: List<Color>,
) {
    // Donor anatomy is RTL: the status chip sits on the RIGHT of the row and
    // the measured value is pinned to the LEFT edge.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint.withAlpha(.16f))
                    .border(.8.dp, tint.withAlpha(.45f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    KText(label, size = 10.sp, weight = FontWeight.Bold, color = Color.White, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    KText(
                        value,
                        size = 9.5.sp,
                        weight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50))
                        .background(Color.White.withAlpha(.10f))
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(bar))
                    )
                }
            }
        }
    }
}

@Composable
private fun RefHealthGauge(percent: Int, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * .46f
            drawCircle(Brush.radialGradient(listOf(Color(0xFF141034), Color(0xFF080620)), center = center, radius = r * .92f), radius = r * .92f)
            val sweep = Brush.sweepGradient(listOf(V2Cyan, Color(0xFFFBF980), V2Pink, V2Violet, V2Cyan), center)
            // Soft rainbow bloom behind the ring (reference glow).
            drawArc(
                sweep,
                startAngle = -90f,
                sweepAngle = 360f * percent.coerceIn(0, 100) / 100f,
                useCenter = false,
                style = Stroke(9.dp.toPx(), cap = StrokeCap.Round),
                alpha = .30f,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
            )
            drawCircle(Color.White.withAlpha(.08f), radius = r, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawArc(
                // Reference ring: cyan at 3 o'clock, yellow at 6, magenta at
                // 9, violet at 12 — sweepGradient starts at 3 o'clock.
                sweep,
                startAngle = -90f,
                sweepAngle = 360f * percent.coerceIn(0, 100) / 100f,
                useCenter = false,
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round),
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
            )
        }
        CompositionLocalProvider(LocalKnouxOnDark provides true) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                KText(if (percent > 0) "$percent%" else "—", size = 21.sp, weight = FontWeight.Black, color = Color.White, maxLines = 1)
                KText("صحة الجهاز", size = 7.5.sp, color = V2Soft, maxLines = 1)
                Spacer(Modifier.height(1.dp))
                Icon(Icons.Rounded.Verified, null, tint = RefGold, modifier = Modifier.size(10.dp))
            }
        }
    }
}

/* ------------------------------------------------------------------ *
 * Central scan stage — recovered donor composition:
 *   • the luminous K orb in the middle,
 *   • "Smart Insights" on the LEFT and "Real Protection" on the RIGHT,
 *   • a status chip that mirrors the REAL DeepScanViewModel state.
 * ------------------------------------------------------------------ */

@Composable
private fun RefHomeScanStage(
    state: DeepScanUiState,
    onScan: () -> Unit,
    onInsights: () -> Unit,
    onProtection: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(206.dp)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(V2Violet.copy(alpha = .30f), V2Cyan.copy(alpha = .08f), Color.Transparent),
                    center = Offset(size.width * .5f, size.height * .52f),
                    radius = size.width * .44f,
                ),
                radius = size.width * .44f,
                center = Offset(size.width * .5f, size.height * .52f),
            )
        }
        RefSideActionCard(
            title = "ذكاء ذكي",
            subtitle = "+ AI Insights",
            icon = Icons.Rounded.AutoAwesome,
            accent = RefGold,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 2.dp, y = 20.dp),
            onClick = onInsights,
        )
        RefSideActionCard(
            title = "حماية واضحة",
            subtitle = "Real Protection",
            icon = Icons.Rounded.Shield,
            accent = RefGold,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-2).dp, y = 20.dp),
            onClick = onProtection,
        )
        RefScanOrb(
            state = state,
            onStart = onScan,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 2.dp),
        )
    }
}

/**
 * The recovered donor status chip.
 *
 * The donor shipped a hardcoded "جاهز 72%" — a fabricated number. Here the
 * chip mirrors the real DeepScanUiState instead: what the engine is actually
 * doing right now, and nothing else.
 */
private fun RefScanStatusChip(state: DeepScanUiState): Pair<String, Color> = when (state) {
    is DeepScanUiState.Idle -> "جاهز للفحص" to V2Cyan
    is DeepScanUiState.Running -> "جارٍ الفحص · ${state.completed} من 6" to V2Cyan
    is DeepScanUiState.Completed -> "اكتمل الفحص" to V2Green
    is DeepScanUiState.Cancelled -> "تم الإلغاء" to V2Amber
    is DeepScanUiState.Failed -> "تعذّر الفحص" to V2Red
}

@Composable
private fun RefScanOrb(
    state: DeepScanUiState,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = rememberMotionEnabled()
    val transition = rememberInfiniteTransition(label = "refOrb")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (motion) 360f else 0f,
        animationSpec = infiniteRepeatable(tween(26000, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart),
        label = "orbSpin",
    )
    val pulse by transition.animateFloat(
        initialValue = .82f,
        targetValue = if (motion) 1f else .9f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orbPulse",
    )
    val running = state.isRunning()
    val (chipText, chipColor) = RefScanStatusChip(state)
    Box(modifier.size(176.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * .5f
            val orbR = 78.dp.toPx()
            val orbCy = size.height * .46f
            // Outer halo — strong luminous bloom like the approved art.
            drawCircle(
                Brush.radialGradient(
                    listOf(V2Violet.withAlpha(.5f * pulse), V2Cyan.withAlpha(.24f), Color.Transparent),
                    center = Offset(cx, orbCy),
                    radius = orbR * 1.6f,
                ),
                radius = orbR * 1.6f,
                center = Offset(cx, orbCy),
            )
            // Multi-ring neon rim: white-hot outer edge, violet→cyan→gold sweep.
            for (i in 0 until 4) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(Color.White, V2Cyan, V2Violet, V2Pink, RefGold, Color.White),
                        center = Offset(cx, orbCy),
                    ),
                    radius = orbR + 1.5.dp.toPx() - i * 3.4.dp.toPx(),
                    center = Offset(cx, orbCy),
                    style = Stroke((4.6f - i * 1.05f).dp.toPx(), cap = StrokeCap.Round),
                    alpha = 1f - i * .18f,
                )
            }
            // Rotating specular arc — the ring spins faster while a scan runs.
            drawArc(
                Brush.sweepGradient(listOf(Color.Transparent, Color.White.withAlpha(.95f), Color.Transparent), Offset(cx, orbCy)),
                startAngle = spin,
                sweepAngle = if (running) 110f else 70f,
                useCenter = false,
                style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round),
                alpha = if (running) 1f else .8f,
            )
            // Dark glass core.
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF1C1240), Color(0xFF0B0724), Color(0xFF060414)), center = Offset(cx, orbCy), radius = orbR * .88f),
                radius = orbR * .88f,
                center = Offset(cx, orbCy),
            )
        }
        // The interactive core: the official K mark + the real scan state.
        Column(
            Modifier
                .size(132.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF25115C), Color(0xFF0F082B))))
                .border(1.dp, V2Cyan.copy(alpha = .40f), CircleShape)
                .semantics { contentDescription = "فحص ذكي شامل — $chipText" }
                .clickable(
                    onClickLabel = if (running) "فتح الفحص العميق" else "بدء الفحص العميق",
                    onClick = onStart,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CompositionLocalProvider(LocalKnouxOnDark provides true) {
                Image(
                    painter = painterResource(R.drawable.knoux_symbol_alpha),
                    contentDescription = "KNOUX AI",
                    modifier = Modifier.size(45.dp),
                )
                Spacer(Modifier.height(3.dp))
                KText("فحص ذكي شامل", size = 12.5.sp, weight = FontWeight.Bold, color = Color.White, maxLines = 1)
                KText("Deep Scan", size = 8.5.sp, color = V2Soft, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(V2Pink.copy(alpha = .20f), V2Cyan.copy(alpha = .20f))))
                        .border(1.dp, chipColor.copy(alpha = .34f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    KText(chipText, size = 7.5.sp, color = chipColor, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RefSideActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    V2GlassCard(
        modifier = modifier
            .width(104.dp)
            .height(74.dp)
            .semantics { contentDescription = "$title، $subtitle" }
            .clickable(onClickLabel = title, onClick = onClick),
        padding = 8.dp,
        radius = 16.dp,
        glow = accent,
        borderAlpha = .52f,
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.height(3.dp))
            KText(title, size = 10.5.sp, weight = FontWeight.Bold, color = Color.White, maxLines = 1)
            KText(subtitle, size = 7.2.sp, color = V2Soft, maxLines = 1)
        }
    }
}

/* ------------------------------------------------------------------ *
 * Service grid — the recovered donor grid plus the ecosystem row:
 * fifteen premium tiles in three rows of five, in the donor's right→left
 * order, each opening a real service.
 * ------------------------------------------------------------------ */

@Composable
private fun RefServiceGrid(onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RefTileRow(refTileRowOne, onNavigate)
        RefTileRow(refTileRowTwo, onNavigate)
        // The ecosystem row is labelled so the eye reads a hierarchy:
        // core device services first, integrations and power tools second.
        RefSectionLabel("تكاملات ومركز المطور")
        RefTileRow(refTileRowThree, onNavigate)
    }
}

/** A small, quiet section rule — gold hairline plus a real label. */
@Composable
private fun RefSectionLabel(title: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 14.dp, height = 2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(RefGold.copy(alpha = .70f)),
        )
        Spacer(Modifier.width(7.dp))
        KText(
            title,
            size = 10.sp,
            weight = FontWeight.Bold,
            color = RefGold.copy(alpha = .92f),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun RefTileRow(tiles: List<RefTile>, onNavigate: (String) -> Unit) {
    // RTL row: the first tile of the donor order lands on the RIGHT edge.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tiles.forEach { tile ->
                RefServiceTile(tile, Modifier.weight(1f)) { onNavigate(tile.route) }
            }
        }
    }
}

@Composable
private fun RefServiceTile(tile: RefTile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(15.dp)
    val edge = if (tile.goldEdge) RefGold else tile.accent
    // The ecosystem row wears a gold hairline so an integration never reads
    // like a core device service.
    val borderModifier = if (tile.goldEdge) {
        Modifier.border(
            1.2.dp,
            Brush.linearGradient(listOf(RefGold.copy(alpha = .72f), edge.copy(alpha = .40f))),
            shape,
        )
    } else {
        Modifier.border(1.dp, edge.copy(alpha = .40f), shape)
    }
    Column(
        modifier
            .height(94.dp)
            .scale(if (pressed) .97f else 1f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF25124F).copy(alpha = .92f),
                        Color(0xFF0C0724).copy(alpha = .97f),
                    )
                )
            )
            .then(borderModifier)
            .semantics { contentDescription = tile.title }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = tile.title,
                onClick = onClick,
            )
            .padding(horizontal = 3.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (tile.glyph != null) {
            RefTileGlyph(tile.glyph, tile.accent, 46.dp)
        } else {
            V2RasterTile(image = tile.art, size = 48.dp, accent = tile.accent)
        }
        Spacer(Modifier.height(2.dp))
        KText(
            tile.title,
            size = 8.2.sp,
            weight = FontWeight.SemiBold,
            color = Color.White,
            lineHeight = 10.5.sp,
            align = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** Neon glyph cell for the one donor tile that shipped as a vector mark. */
@Composable
private fun RefTileGlyph(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = .32f), Color.Transparent),
                    radius = this.size.minDimension * .54f,
                ),
                radius = this.size.minDimension * .54f,
            )
            drawOval(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, accent.copy(alpha = .58f), Color.Transparent)
                ),
                topLeft = Offset(this.size.width * .13f, this.size.height * .92f),
                size = Size(this.size.width * .74f, 2.dp.toPx()),
            )
        }
        Icon(icon, null, tint = accent, modifier = Modifier.size(size * .54f))
    }
}

/* ------------------------------------------------------------------ *
 * PRO banner — crown + laurels left, مزايا KNOUX AI Pro right, gold arrow
 * ------------------------------------------------------------------ */

@Composable
private fun RefProBanner(onPro: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF2A10AB), Color(0xFF121768), Color(0xFF1D1170))))
            .drawBehind {
                // Aurora ribbons sweeping the banner, as in the reference.
                val ribbon = Path().apply {
                    moveTo(-8f, size.height * .78f)
                    cubicTo(size.width * .18f, size.height * .05f, size.width * .45f, size.height * .95f, size.width * .72f, size.height * .35f)
                    cubicTo(size.width * .9f, size.height * .05f, size.width, size.height * .5f, size.width + 8f, size.height * .25f)
                }
                drawPath(ribbon, Brush.horizontalGradient(listOf(Color.Transparent, V2Pink.withAlpha(.55f), V2Cyan.withAlpha(.4f), Color.Transparent)), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF3510EB).withAlpha(.5f), Color.Transparent), center = Offset(size.width * .08f, size.height * .5f), radius = size.width * .3f), radius = size.width * .3f, center = Offset(size.width * .08f, size.height * .5f))
            }
            .border(1.3.dp, Brush.linearGradient(listOf(V2Violet.withAlpha(.9f), RefGold.withAlpha(.7f), V2Cyan.withAlpha(.7f))), shape)
            .semantics { contentDescription = "مزايا KNOUX AI Pro" }
            .clickable(role = Role.Button, onClickLabel = "مزايا KNOUX AI Pro", onClick = onPro),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            // RTL: text block first (right), arrow last (left)… reference has
            // the arrow on the RIGHT and crown on the LEFT, so pin LTR order.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                // Left: gold crown + laurels + PRO pill.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RefLaurel(mirror = false)
                    Spacer(Modifier.width(3.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CrownGold(size = 22.dp, color = RefGold)
                        Box(
                            Modifier.clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF8A5A12), RefGold, Color(0xFF8A5A12))))
                                .padding(horizontal = 7.dp, vertical = 1.dp),
                        ) {
                            CompositionLocalProvider(LocalKnouxOnDark provides true) {
                                KText("PRO", size = 7.5.sp, weight = FontWeight.Black, color = Color(0xFF241503), letterSpacing = .6.sp)
                            }
                        }
                    }
                    Spacer(Modifier.width(3.dp))
                    RefLaurel(mirror = true)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.width(1.dp).height(30.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Color.White.withAlpha(.35f), Color.Transparent))))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    CompositionLocalProvider(LocalKnouxOnDark provides true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KText("مزايا", size = 13.sp, weight = FontWeight.Black, color = Color.White, maxLines = 1)
                            Spacer(Modifier.width(4.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    "KNOUX AI",
                                    style = androidx.compose.ui.text.TextStyle(
                                        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE6E0F5), Color(0xFFB9ACD8))),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    ),
                                    maxLines = 1,
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    "Pro",
                                    style = androidx.compose.ui.text.TextStyle(
                                        brush = Brush.verticalGradient(listOf(RefGoldBright, RefGold, Color(0xFFD99A2B))),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                        KText("أداء أعلى · تحليل أعمق · تنظيف أذكى", size = 9.sp, color = V2Soft, maxLines = 1)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .border(1.4.dp, RefGold, CircleShape)
                        .background(Color(0xFF241503).withAlpha(.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.ChevronRight, null, tint = RefGoldBright, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}