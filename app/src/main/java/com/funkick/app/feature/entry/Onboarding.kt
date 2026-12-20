package com.funkick.app.feature.entry

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.model.Category
import com.funkick.app.core.ui.CategoryCover
import com.funkick.app.core.ui.FKButton
import com.funkick.app.core.ui.Tag
import kotlinx.coroutines.launch

private data class Page(val title: String, val body: String, val category: Category, val seed: Int, val chips: List<String>)

private val pages = listOf(
    Page("Find your crew", "Small groups heading out this weekend, near you. No waiting on the group chat that never replies.", Category.TRIPS, 4, listOf("Groups of 3 or more", "Chennai")),
    Page("Make it a plan", "Join one in a tap or kick off your own. Time, place and crew, sorted.", Category.CAFE, 9, listOf("Open or approval", "Crew chat")),
    Page("Go places, safely", "Public meeting points, verified members and show-up scores. Built for plans, not for dating.", Category.EXPLORE, 2, listOf("Verified", "Report and block")),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val c = FK.colors
    val wash by animateColorAsState(lerp(c.sand, pages[pager.currentPage].category.tone, 0.10f), tween(Motion.EMPHASIZED), label = "wash")
    val last = pager.currentPage == pages.lastIndex

    Column(Modifier.fillMaxSize().background(wash).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Wordmark()
            Spacer(Modifier.weight(1f))
            TextButton(onDone) { Text("Skip", color = c.stone) }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { index ->
            val page = pages[index]
            fun offset() = (pager.currentPage - index) + pager.currentPageOffsetFraction
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)) {
                    CategoryCover(
                        page.category,
                        Modifier.fillMaxSize().graphicsLayer { translationX = offset() * size.width * 0.25f }.clip(MaterialTheme.shapes.extraLarge),
                    )
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(16.dp).graphicsLayer { translationX = offset() * -size.width * 0.9f },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        page.chips.forEach { Tag(it, Modifier.floating(), solid = true) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(page.title, style = MaterialTheme.typography.displayMedium, color = c.ink)
                Spacer(Modifier.height(8.dp))
                Text(page.body, style = MaterialTheme.typography.bodyLarge, color = c.stone, minLines = 3)
            }
        }
        Row(
            Modifier.padding(horizontal = 24.dp, vertical = 16.dp).semantics { contentDescription = "Page ${pager.currentPage + 1} of ${pages.size}" },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(pages.size) { i ->
                val width by animateDpAsState(if (i == pager.currentPage) 28.dp else 8.dp, Motion.kick(), label = "dot")
                Box(Modifier.size(width.coerceAtLeast(0.dp), 8.dp).background(if (i == pager.currentPage) c.kick else c.line, CircleShape))
            }
        }
        FKButton(
            if (last) "Get started" else "Next",
            onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 16.dp),
        )
    }
}
