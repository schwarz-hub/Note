package com.example.planner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Hlavná karta zápisníka s dynamickou textúrou materiálu (koža, karbón, velúr, mach, oceľ)
 * a kovovou špirálou na hornej hrane.
 */
@Composable
fun LeatherNotebookContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalPlannerTheme.current
    val coverShape = RoundedCornerShape(24.dp)

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 14.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = coverShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black,
                )
                .clip(coverShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            theme.surfaceTop,
                            theme.surfaceMid,
                            theme.surfaceBottom,
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Black.copy(alpha = 0.65f),
                        )
                    ),
                    shape = coverShape,
                )
                .drawWithContent {
                    // Vykreslenie špecifickej textúry zvoleného materiálu na pozadí obalu
                    drawMaterialTexture(theme)
                    drawContent()
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 24.dp, start = 14.dp, end = 14.dp, bottom = 14.dp),
                content = content,
            )
        }

        // Ilúzia kovovej špirály na hornom okraji zápisníka
        SpiralBindingHeader(
            theme = theme,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(horizontal = 24.dp)
                .align(Alignment.TopCenter),
        )
    }
}

private fun DrawScope.drawMaterialTexture(theme: NotebookThemeSpec) {
    when (theme.materialType) {
        NotebookMaterialType.MATTE_LEATHER -> {
            val inset = 7.dp.toPx()
            drawRoundRect(
                color = theme.stitchColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                        0f,
                    ),
                ),
            )
        }

        NotebookMaterialType.CARBON_FIBER -> {
            // Tkaný uhlíkový vzor jemných šikmých línií
            val step = 12.dp.toPx()
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(x, 0f),
                    end = Offset(x + size.height, size.height),
                    strokeWidth = 3.dp.toPx(),
                )
                x += step
            }
            val inset = 6.dp.toPx()
            drawRoundRect(
                color = theme.stitchColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx()),
            )
        }

        NotebookMaterialType.SUEDE_VELOUR -> {
            // Mäkký zamatový lesk + dvojité jemné orámovanie
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.accent.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.25f),
                    radius = size.maxDimension * 0.7f,
                )
            )
            val inset = 8.dp.toPx()
            drawRoundRect(
                color = theme.stitchColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        NotebookMaterialType.PEBBLED_MOSS -> {
            // Mosadzné prešívanie kože + jemné zrnité bodky
            val step = 18.dp.toPx()
            var y = 20f
            while (y < size.height) {
                var x = 20f
                while (x < size.width) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.018f),
                        radius = 1.1.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += step
                }
                y += step
            }
            val inset = 7.dp.toPx()
            drawRoundRect(
                color = theme.stitchColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                        0f,
                    ),
                ),
            )
        }

        NotebookMaterialType.BRUSHED_STEEL -> {
            // Horizontálne jemné brúsené kovové vlasočnice
            val step = 6.dp.toPx()
            var y = 0f
            var idx = 0
            while (y < size.height) {
                val alpha = if (idx % 3 == 0) 0.03f else 0.012f
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.7.dp.toPx(),
                )
                y += step
                idx++
            }
            val inset = 6.dp.toPx()
            drawRoundRect(
                color = theme.stitchColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

@Composable
private fun SpiralBindingHeader(
    theme: NotebookThemeSpec,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val ringCount = 9
        val spacing = size.width / ringCount
        val holeRadius = 4.5.dp.toPx()
        val ringWidth = 5.5.dp.toPx()
        val ringHeight = 26.dp.toPx()

        for (i in 0 until ringCount) {
            val centerX = spacing * i + spacing / 2f
            val holeY = size.height - 6.dp.toPx()

            drawCircle(
                color = Color(0xFF060607),
                radius = holeRadius,
                center = Offset(centerX, holeY),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = holeRadius,
                center = Offset(centerX, holeY),
                style = Stroke(width = 0.8.dp.toPx()),
            )

            for (offsetDx in listOf(-3.dp.toPx(), 3.dp.toPx())) {
                val left = centerX + offsetDx - ringWidth / 2f
                val top = 2.dp.toPx()

                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(left + 1.dp.toPx(), top + 2.dp.toPx()),
                    size = Size(ringWidth, ringHeight),
                    cornerRadius = CornerRadius(ringWidth / 2f, ringWidth / 2f),
                )

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            theme.spiralDark,
                            theme.spiralMid,
                            theme.spiralHighlight,
                            theme.spiralDark,
                        ),
                        startX = left,
                        endX = left + ringWidth,
                    ),
                    topLeft = Offset(left, top),
                    size = Size(ringWidth, ringHeight),
                    cornerRadius = CornerRadius(ringWidth / 2f, ringWidth / 2f),
                )

                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(left + ringWidth * 0.38f, top + 3.dp.toPx()),
                    end = Offset(left + ringWidth * 0.38f, top + ringHeight - 5.dp.toPx()),
                    strokeWidth = 0.9.dp.toPx(),
                )
            }
        }
    }
}

/**
 * Horná lišta zápisníka: vľavo hamburger menu + čas/dátum, v strede meniny, vpravo počasie.
 */
@Composable
fun NotebookTopBar(
    clock: ClockSnapshot,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Vľavo: Hamburger menu + aktuálny čas (HH:mm) a dátum
            Row(
                modifier = Modifier.weight(1.3f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("hamburger_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = stringResource(id = R.string.cd_hamburger_menu),
                        tint = theme.ivoryText,
                        modifier = Modifier.size(21.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = clock.timeText,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 19.sp,
                        letterSpacing = 2.sp,
                        color = theme.ivoryText,
                        modifier = Modifier.testTag("top_clock_text"),
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = clock.dateLine,
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.2.sp,
                        color = theme.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // V strede: Meniny zo slovenského zoznamu
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(id = R.string.label_nameday_prefix),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.sp,
                    letterSpacing = 2.sp,
                    color = theme.mutedText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = clock.nameDay,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.8.sp,
                    color = theme.accent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("top_nameday_text"),
                )
            }

            // Vpravo: Statická teplota a ikona počasia
            Row(
                modifier = Modifier
                    .weight(0.65f)
                    .padding(end = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = stringResource(id = R.string.cd_weather_icon),
                    tint = theme.accent,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(id = R.string.static_temperature),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    letterSpacing = 1.4.sp,
                    color = theme.ivoryText,
                )
            }
        }

        // Oddeľovacia čiara s rytým názvom témy / DISCIPLÍNA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(0.8.dp)
                    .background(theme.divider)
            )
            Text(
                text = "${stringResource(id = R.string.planner_subtitle)} · ${theme.title}",
                fontFamily = FontFamily.Serif,
                fontSize = 8.sp,
                letterSpacing = 2.8.sp,
                color = theme.mutedText.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(0.8.dp)
                    .background(theme.divider)
            )
        }
    }
}

/**
 * Riadok záložiek (POZNÁMKY, TASKY, KALENDÁR) s plynulou farebnou animáciou.
 */
@Composable
fun NotebookTabBar(
    selectedTab: PlannerTab,
    onSelectTab: (PlannerTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current
    val tabs = listOf(
        PlannerTab.NOTES to stringResource(id = R.string.tab_notes),
        PlannerTab.TASKS to stringResource(id = R.string.tab_tasks),
        PlannerTab.CALENDAR to stringResource(id = R.string.tab_calendar),
        PlannerTab.AI to stringResource(id = R.string.tab_ai),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { (tab, title) ->
            val isSelected = tab == selectedTab
            val textColor by animateColorAsState(
                targetValue = if (isSelected) theme.ivoryText else theme.mutedText,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "tab_text_color",
            )
            val indicatorColor by animateColorAsState(
                targetValue = if (isSelected) theme.accent else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "tab_indicator_color",
            )
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) theme.pageCardTop else Color.Transparent,
                label = "tab_bg_color",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("tab_${tab.name.lowercase()}")
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(
                        width = if (isSelected) 0.8.dp else 0.dp,
                        color = if (isSelected) theme.accentMuted.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = theme.accent),
                        onClick = { onSelectTab(tab) },
                    )
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 9.sp,
                        letterSpacing = 1.1.sp,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(indicatorColor)
                    )
                }
            }
        }
    }
}


