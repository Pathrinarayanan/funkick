package com.funkick.app.core.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.model.User

enum class ButtonKind { KICK, INK, OUTLINE, DANGER }

/** The brand button. Morphs between label and spinner while [loading]. */
@Composable
fun FKButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.KICK,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val c = FK.colors
    val (bg, fg) = when (kind) {
        ButtonKind.KICK -> c.kick to c.onKick
        ButtonKind.INK -> c.ink to c.onInk
        ButtonKind.OUTLINE -> Color.Transparent to c.ink
        ButtonKind.DANGER -> Color.Transparent to c.danger
    }
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, label = "enabled")
    Surface(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(CircleShape)
            .kickClick(enabled && !loading, onClick = onClick),
        shape = CircleShape,
        color = bg.copy(alpha = bg.alpha * alpha),
        contentColor = fg.copy(alpha = alpha),
        border = if (kind == ButtonKind.OUTLINE || kind == ButtonKind.DANGER) BorderStroke(1.5.dp, c.line) else null,
    ) {
        AnimatedContent(
            targetState = loading to text,
            transitionSpec = { (fadeIn(tween(Motion.STANDARD)) + scaleIn(initialScale = 0.85f)) togetherWith fadeOut(tween(Motion.QUICK)) },
            contentAlignment = Alignment.Center,
            label = "button",
        ) { (busy, label) ->
            Row(
                Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(22.dp).semantics { contentDescription = "Loading" }, color = fg, strokeWidth = 2.5.dp)
                } else {
                    if (icon != null) {
                        Icon(icon, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun FKCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = FK.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier
            .then(if (onClick != null) Modifier.kickClick(onClick = onClick) else Modifier)
            .shadow(if (c.isDark) 0.dp else 10.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(shape)
            .background(c.surface),
        content = content,
    )
}

/** A person, shown as initials on a gradient derived from their id, or their own photo. */
@Composable
fun Avatar(user: User, size: Dp = 40.dp, modifier: Modifier = Modifier, ring: Color? = null) {
    val hues = listOf(Color(0xFF0B6E77), Color(0xFFA8502F), Color(0xFF3B4A8C), Color(0xFF2F6B4F), Color(0xFF7A3E6D), Color(0xFF8A5A3B))
    val base = hues[Math.floorMod(user.id.hashCode(), hues.size)]
    val initials = user.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
    Box(
        modifier
            .size(size)
            .then(if (ring != null) Modifier.background(ring, CircleShape).padding(2.dp) else Modifier)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(base, lerp(base, Color.Black, 0.35f))))
            .semantics { contentDescription = user.name },
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, color = Color.White, fontFamily = Satoshi, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.36f).sp)
        if (user.photoUri != null) {
            AsyncImage(user.photoUri, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
    }
}

/** Overlapping crew avatars that fan in one by one. */
@Composable
fun AvatarStack(users: List<User>, modifier: Modifier = Modifier, max: Int = 4, size: Dp = 32.dp) {
    val shown = users.take(max)
    val extra = users.size - shown.size
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(-(size / 3.2f))) {
        shown.forEachIndexed { i, u ->
            key(u.id) { Avatar(u, size, Modifier.enter(i, 10), ring = FK.colors.surface) }
        }
        if (extra > 0) {
            Box(
                Modifier.size(size).background(FK.colors.surface, CircleShape).padding(2.dp).background(FK.colors.surfaceAlt, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("+$extra", style = MaterialTheme.typography.labelSmall, color = FK.colors.ink) }
        }
    }
}

/** Animated ring showing how full a crew is. */
@Composable
fun SpotsRing(filled: Int, capacity: Int, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val target = if (capacity == 0) 0f else filled.toFloat() / capacity
    val progress = remember { Animatable(0f) }
    LaunchedEffect(target) { progress.animateTo(target, Motion.kick()) }
    val color = if (filled >= capacity) FK.colors.gold else FK.colors.kick
    val track = FK.colors.surfaceAlt
    Box(
        modifier.size(size).semantics(mergeDescendants = true) { contentDescription = "$filled of $capacity spots taken" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            val inset = s.width / 2
            val box = androidx.compose.ui.geometry.Size(this.size.width - s.width, this.size.height - s.width)
            val at = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, at, box, style = s)
            drawArc(color, -90f, 360f * progress.value, false, at, box, style = s)
        }
        AnimatedContent(filled, transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) }, label = "count") {
            Text("$it/$capacity", style = MaterialTheme.typography.labelMedium, color = FK.colors.ink)
        }
    }
}

/** Small tinted label. Always pairs colour with text so meaning never relies on colour. */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, color: Color = FK.colors.stone, icon: ImageVector? = null, solid: Boolean = false) {
    Row(
        modifier
            .background(if (solid) FK.colors.surface.copy(alpha = 0.94f) else color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (solid) FK.colors.ink else color
        if (icon != null) {
            Icon(icon, null, Modifier.size(14.dp), tint = fg)
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}

@Composable
fun VerifiedMark(size: Dp = 16.dp) =
    Icon(Icons.Rounded.Verified, "Verified", Modifier.size(size), tint = FK.colors.lagoon)

@Composable
fun RatingText(rating: Double, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Star, "Rating", Modifier.size(15.dp), tint = FK.colors.gold)
        Spacer(Modifier.width(3.dp))
        Text("%.1f".format(rating), style = MaterialTheme.typography.labelMedium, color = FK.colors.ink)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, color = FK.colors.ink, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null) TextButton(onAction) { Text(action, style = MaterialTheme.typography.labelLarge) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FKTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = FK.colors.sand, scrolledContainerColor = FK.colors.sand),
    )
}

/** Floating illustration, a short explanation and one action. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.floating().size(120.dp).background(FK.colors.surfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
            KickMark(size = 62.dp, stroke = FK.colors.stone)
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = FK.colors.stone, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            FKButton(action, onAction, kind = ButtonKind.INK)
        }
    }
}

@Composable
fun Skeleton(modifier: Modifier = Modifier, radius: Dp = 20.dp) {
    val c = FK.colors
    Box(modifier.clip(RoundedCornerShape(radius)).shimmer(c.surfaceAlt, c.surface.copy(alpha = 0.8f)))
}
