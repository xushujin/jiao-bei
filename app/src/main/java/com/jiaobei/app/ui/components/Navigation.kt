package com.jiaobei.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.ui.theme.JbTheme

enum class MainTab(val label: String, val glyph: String) {
    HOME("问卜", "问"),
    HISTORY("卦录", "录"),
    SETTINGS("设置", "设"),
    ABOUT("关于", "志"),
}

@Composable
fun JbTopBrand(modifier: Modifier = Modifier) {
    val p = JbTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandLogo(size = 42.dp, corner = 13.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "筊杯",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink,
                    letterSpacing = 3.sp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "JiaoBei",
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = p.gold,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Text(
                text = "二筊落定 · 心诚则明",
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = p.inkMuted,
            )
        }
        val pillShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .clip(pillShape)
                .background(p.surfaceRaised.copy(alpha = 0.55f))
                .border(1.dp, p.goldSoft.copy(alpha = 0.5f), pillShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(p.cinnabar),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = p.displayName,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Floating capsule navigation bar with a spring-animated sliding selection pill. */
@Composable
fun JbBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val barShape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (p.isDark) 18.dp else 14.dp,
                    shape = barShape,
                    ambientColor = p.shadow.copy(alpha = 0.55f),
                    spotColor = p.shadow.copy(alpha = 0.50f),
                )
                .clip(barShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            p.surfaceRaised.copy(alpha = 0.98f),
                            p.surface.copy(alpha = 0.96f),
                        ),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            p.highlight.copy(alpha = if (p.isDark) 0.35f else 0.85f),
                            p.goldSoft.copy(alpha = 0.45f),
                        ),
                    ),
                    shape = barShape,
                )
                .padding(5.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val tabs = MainTab.entries
                val itemWidth = maxWidth / tabs.size
                val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "tabSliderOffset",
                )
                val pillShape = RoundedCornerShape(27.dp)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(itemWidth)
                        .fillMaxHeight()
                        .padding(2.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = pillShape,
                            ambientColor = p.cinnabarDeep.copy(alpha = 0.55f),
                            spotColor = p.cinnabarDeep.copy(alpha = 0.55f),
                        )
                        .clip(pillShape)
                        .background(Brush.verticalGradient(listOf(p.cinnabar, p.cinnabarDeep)))
                        .border(1.dp, p.goldSoft.copy(alpha = 0.72f), pillShape),
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        BottomBarItem(
                            tab = tab,
                            selected = tab == selected,
                            onClick = { onSelect(tab) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val contentColor by animateColorAsState(
        targetValue = if (selected) p.onCinnabar else p.inkMuted,
        animationSpec = tween(180),
        label = "tabContent",
    )
    val glyphColor by animateColorAsState(
        targetValue = if (selected) p.onCinnabar else p.inkMuted,
        animationSpec = tween(180),
        label = "tabGlyph",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "tabIconScale",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(27.dp))
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(27.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tab.glyph,
                color = glyphColor,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.size(1.dp))
        Text(
            text = tab.label,
            color = contentColor,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}