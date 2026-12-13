package com.example.planner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import com.example.ui.theme.DangerMuted
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Bočné hamburger menu (NASTAVENIA) so zrolovanou témou,
 * mechanickým počítadlom klikov a kalkulačkou.
 */
@Composable
fun SettingsDrawerContent(
    activeTheme: NotebookThemeSpec,
    clickCount: Int,
    counterSoundId: String,
    accountDisplayName: String? = null,
    accountEmail: String? = null,
    onSignOut: (() -> Unit)? = null,
    onSelectTheme: (NotebookThemeSpec) -> Unit,
    onIncrementCounter: () -> Unit,
    onResetCounter: () -> Unit,
    onSelectCounterSound: (String) -> Unit,
    onPreviewCounterSound: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Téma, počítadlo klikov a kalkulačka sú v nastaveniach predvolene zrolované
    var isThemeExpanded by remember { mutableStateOf(false) }
    var isCounterExpanded by remember { mutableStateOf(false) }
    var isCalculatorExpanded by remember { mutableStateOf(false) }

    ModalDrawerSheet(
        drawerContainerColor = activeTheme.surfaceMid,
        drawerContentColor = activeTheme.ivoryText,
        modifier = modifier
            .width(316.dp)
            .testTag("settings_drawer"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hlavička menu NASTAVENIA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.settings_title),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    letterSpacing = 3.sp,
                    color = activeTheme.ivoryText,
                )
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.testTag("close_settings_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_close_menu),
                        tint = activeTheme.mutedText,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(activeTheme.divider)
            )

            // 1. Zrolovaná sekcia TÉMA A MATERIÁL
            CollapsibleThemeSection(
                activeTheme = activeTheme,
                isExpanded = isThemeExpanded,
                onToggleExpand = { isThemeExpanded = !isThemeExpanded },
                onSelectTheme = onSelectTheme,
            )

            // 2. Zrolované mechanické počítadlo klikov v štýle referenčného obrázka + 20 sci-fi zvukov
            MechanicalCounterCard(
                theme = activeTheme,
                count = clickCount,
                selectedSoundId = counterSoundId,
                isExpanded = isCounterExpanded,
                onToggleExpand = { isCounterExpanded = !isCounterExpanded },
                onIncrement = onIncrementCounter,
                onReset = onResetCounter,
                onSelectSound = onSelectCounterSound,
                onPreviewSound = onPreviewCounterSound,
            )

            // 3. Zrolovaná kalkulačka
            RetroCalculatorCard(
                theme = activeTheme,
                isExpanded = isCalculatorExpanded,
                onToggleExpand = { isCalculatorExpanded = !isCalculatorExpanded },
            )

            // 4. Google účet a odhlásenie (ak je používateľ prihlásený)
            if (onSignOut != null) {
                AccountSignOutCard(
                    theme = activeTheme,
                    displayName = accountDisplayName,
                    email = accountEmail,
                    onSignOut = onSignOut,
                )
            }
        }
    }
}

@Composable
private fun AccountSignOutCard(
    theme: NotebookThemeSpec,
    displayName: String?,
    email: String?,
    onSignOut: () -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_account_card")
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
            .border(1.dp, theme.divider, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(id = R.string.settings_account_title),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
                color = theme.ivoryText,
            )
        }
        Text(
            text = displayName?.takeIf { it.isNotBlank() }
                ?: stringResource(id = R.string.settings_account_signed_in),
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = theme.ivoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!email.isNullOrBlank()) {
            Text(
                text = email,
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                color = theme.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_sign_out_button")
                .clip(RoundedCornerShape(10.dp))
                .background(theme.editorFieldBg)
                .border(0.9.dp, DangerMuted.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = DangerMuted),
                    onClick = onSignOut,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = DangerMuted,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(id = R.string.settings_btn_sign_out),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                color = DangerMuted,
            )
        }
    }
}

/**
 * Zrolovateľný panel pre výber farebnej variácie a materiálu.
 */
@Composable
private fun CollapsibleThemeSection(
    activeTheme: NotebookThemeSpec,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectTheme: (NotebookThemeSpec) -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(activeTheme.pageCardTop, activeTheme.pageCardBottom)))
            .border(1.dp, activeTheme.divider, cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("theme_accordion_header")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = activeTheme.accent),
                    onClick = onToggleExpand,
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = activeTheme.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(id = R.string.dialog_theme_title),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        color = activeTheme.ivoryText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activeTheme.title,
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp,
                        color = activeTheme.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = activeTheme.mutedText,
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                availablePlannerThemes.forEach { option ->
                    val isSelected = option.id == activeTheme.id
                    val optionShape = RoundedCornerShape(10.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("theme_option_${option.id}")
                            .clip(optionShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(option.surfaceTop, option.surfaceBottom)
                                )
                            )
                            .border(
                                width = if (isSelected) 1.4.dp else 0.7.dp,
                                color = if (isSelected) option.accent else option.divider,
                                shape = optionShape,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = option.accent),
                                onClick = { onSelectTheme(option) },
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(option.surfaceMid)
                                .border(1.5.dp, option.accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(option.accent)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                letterSpacing = 1.5.sp,
                                color = option.ivoryText,
                            )
                            Text(
                                text = option.materialDescription,
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.sp,
                                letterSpacing = 0.8.sp,
                                color = option.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = option.accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mechanické počítadlo klikov v štýle priloženého obrázka:
 * zvetrané tmavé pozadie, čierny zapustený rámik s tromi valcovými číslicami (0 0 0),
 * okrúhly kovový nit/tlačidlo pod displejom a možnosť resetovania.
 */
@Composable
private fun MechanicalCounterCard(
    theme: NotebookThemeSpec,
    count: Int,
    selectedSoundId: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSelectSound: (String) -> Unit,
    onPreviewSound: () -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val digitsText = count.coerceAtLeast(0).toString().padStart(3, '0')
    var isSoundPickerExpanded by remember { mutableStateOf(false) }
    val selectedSound = remember(selectedSoundId) { findSciFiSound(selectedSoundId) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
            .border(1.dp, theme.divider, cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("counter_accordion_header")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = theme.accent),
                    onClick = onToggleExpand,
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(id = R.string.settings_counter_title),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        color = theme.ivoryText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$digitsText · ${selectedSound.name}",
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = theme.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = theme.mutedText,
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("counter_reset_button")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = theme.accent),
                                onClick = onReset,
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(id = R.string.cd_reset_counter),
                            tint = theme.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(id = R.string.btn_reset),
                            fontFamily = FontFamily.Serif,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.2.sp,
                            color = theme.accent,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

        // Zvetraná kovovo-drevená doska podľa referenčného obrázka
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF47484A), Color(0xFF28292B), Color(0xFF161618))
                    )
                )
                .border(1.dp, Color(0xFF3A3B3E), RoundedCornerShape(10.dp))
                .drawBehind {
                    // Jemná vertikálna zvetraná textúra ako na referenčnom obrázku
                    val step = 6.dp.toPx()
                    var x = 4f
                    var i = 0
                    while (x < size.width) {
                        val alpha = if (i % 3 == 0) 0.14f else 0.06f
                        drawLine(
                            color = Color.Black.copy(alpha = alpha),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = if (i % 4 == 0) 1.4.dp.toPx() else 0.7.dp.toPx(),
                        )
                        x += step
                        i++
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = theme.accent),
                    onClick = onIncrement,
                )
                .padding(vertical = 14.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Čierny zapustený rámik počítadla s jednotlivými valcami číslic
                Row(
                    modifier = Modifier
                        .testTag("mechanical_counter_display")
                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0A0A0B))
                        .border(1.5.dp, Color(0xFF2A2B2E), RoundedCornerShape(6.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    digitsText.forEachIndexed { idx, digitChar ->
                        MechanicalDigitDrum(
                            digit = digitChar,
                            modifier = Modifier.testTag("counter_digit_$idx"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Malé okrúhle kovové tlačidlo/nit pod počítadlom (ako na obrázku)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("counter_push_button")
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, color = theme.accent),
                            onClick = onIncrement,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        // Tieň pod kovovým tlačidlom
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = r,
                            center = c + Offset(0f, 1.5.dp.toPx()),
                        )
                        // Kovové telo gombíka
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF6B6D72), Color(0xFF2E3033), Color(0xFF141517)),
                                center = c - Offset(r * 0.25f, r * 0.25f),
                            ),
                            radius = r * 0.88f,
                            center = c,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.settings_counter_hint),
            fontFamily = FontFamily.Serif,
            fontSize = 8.sp,
            letterSpacing = 1.2.sp,
            color = theme.mutedText,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Výber z 20 sci-fi zvukov pre kliknutie na počítadlo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.editorFieldBg)
                .border(0.8.dp, theme.divider, RoundedCornerShape(10.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("counter_sound_accordion_header")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = theme.accent),
                        onClick = { isSoundPickerExpanded = !isSoundPickerExpanded },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onPreviewSound,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("counter_sound_preview_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(id = R.string.cd_preview_sound),
                            tint = theme.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.settings_counter_sound_label),
                            fontFamily = FontFamily.Serif,
                            fontSize = 8.sp,
                            letterSpacing = 1.3.sp,
                            color = theme.mutedText,
                        )
                        Text(
                            text = selectedSound.name,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp,
                            color = theme.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("counter_selected_sound_text"),
                        )
                    }
                }
                Icon(
                    imageVector = if (isSoundPickerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = theme.mutedText,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(
                visible = isSoundPickerExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                        .testTag("counter_scifi_sounds_list"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    sciFiSoundCatalog.forEach { sound ->
                        val isSelected = sound.id == selectedSoundId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("counter_sound_${sound.id}")
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) theme.accent.copy(alpha = 0.16f) else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) 0.8.dp else 0.dp,
                                    color = if (isSelected) theme.accentMuted else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = theme.accent),
                                    onClick = { onSelectSound(sound.id) },
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = sound.name,
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp,
                                color = if (isSelected) theme.accent else theme.ivoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = theme.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }
}

@Composable
private fun MechanicalDigitDrum(
    digit: Char,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(34.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060607),
                        Color(0xFF1F2023),
                        Color(0xFF2A2B2F),
                        Color(0xFF17181A),
                        Color(0xFF060607),
                    )
                )
            )
            .border(0.6.dp, Color(0xFF050505), RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Jemný horizontálny odlesk valca
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .background(Color.White.copy(alpha = 0.05f))
        )

        AnimatedContent(
            targetState = digit,
            transitionSpec = {
                (slideInVertically(animationSpec = tween(180)) { -it } + fadeIn(tween(140))) togetherWith
                    (slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(140)))
            },
            label = "odometer_digit_roll",
        ) { targetDigit ->
            Text(
                text = targetDigit.toString(),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = Color(0xFFEBECEE),
            )
        }
    }
}

/**
 * Tmavá kalkulačka v štýle koženého zápisníka priamo v sekcii Nastavenia.
 */
@Composable
private fun RetroCalculatorCard(
    theme: NotebookThemeSpec,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    var displayText by remember { mutableStateOf("0") }
    var expressionLine by remember { mutableStateOf("") }
    var pendingOperand by remember { mutableStateOf<BigDecimal?>(null) }
    var pendingOperator by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    val errorLabel = stringResource(id = R.string.calc_error)

    fun formatDecimal(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        return if (stripped.compareTo(BigDecimal.ZERO) == 0) {
            "0"
        } else {
            stripped.toPlainString()
        }
    }

    fun evaluate(left: BigDecimal, op: String, right: BigDecimal): BigDecimal? {
        return when (op) {
            "+" -> left.add(right)
            "-" -> left.subtract(right)
            "×" -> left.multiply(right, MathContext.DECIMAL64)
            "÷" -> if (right.compareTo(BigDecimal.ZERO) == 0) {
                null
            } else {
                left.divide(right, 8, RoundingMode.HALF_UP)
            }
            else -> right
        }
    }

    fun onKeyPress(key: String) {
        when (key) {
            "C" -> {
                displayText = "0"
                expressionLine = ""
                pendingOperand = null
                pendingOperator = null
                resetOnNextDigit = false
            }

            "⌫" -> {
                if (displayText == errorLabel || resetOnNextDigit) {
                    displayText = "0"
                    resetOnNextDigit = false
                } else {
                    displayText = if (displayText.length <= 1 || displayText == "-") {
                        "0"
                    } else {
                        displayText.dropLast(1)
                    }
                }
            }

            "+/-" -> {
                if (displayText != errorLabel && displayText != "0") {
                    displayText = if (displayText.startsWith("-")) {
                        displayText.removePrefix("-")
                    } else {
                        "-$displayText"
                    }
                }
            }

            "%" -> {
                val cur = displayText.toBigDecimalOrNull() ?: return
                displayText = formatDecimal(cur.divide(BigDecimal(100), 8, RoundingMode.HALF_UP))
                resetOnNextDigit = true
            }

            "." -> {
                if (resetOnNextDigit || displayText == errorLabel) {
                    displayText = "0."
                    resetOnNextDigit = false
                } else if (!displayText.contains(".")) {
                    displayText += "."
                }
            }

            "+", "-", "×", "÷" -> {
                val currentVal = displayText.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val prevVal = pendingOperand
                val prevOp = pendingOperator
                if (prevVal != null && prevOp != null && !resetOnNextDigit) {
                    val result = evaluate(prevVal, prevOp, currentVal)
                    if (result == null) {
                        displayText = errorLabel
                        pendingOperand = null
                        pendingOperator = null
                        expressionLine = ""
                        resetOnNextDigit = true
                        return
                    }
                    pendingOperand = result
                    displayText = formatDecimal(result)
                } else {
                    pendingOperand = currentVal
                }
                pendingOperator = key
                expressionLine = "${formatDecimal(pendingOperand ?: currentVal)} $key"
                resetOnNextDigit = true
            }

            "=" -> {
                val prevVal = pendingOperand ?: return
                val op = pendingOperator ?: return
                val currentVal = displayText.toBigDecimalOrNull() ?: return
                val result = evaluate(prevVal, op, currentVal)
                if (result == null) {
                    displayText = errorLabel
                    expressionLine = ""
                } else {
                    expressionLine = "${formatDecimal(prevVal)} $op ${formatDecimal(currentVal)} ="
                    displayText = formatDecimal(result)
                }
                pendingOperand = null
                pendingOperator = null
                resetOnNextDigit = true
            }

            else -> {
                if (resetOnNextDigit || displayText == "0" || displayText == errorLabel) {
                    displayText = key
                    resetOnNextDigit = false
                } else if (displayText.length < 14) {
                    displayText += key
                }
            }
        }
    }

    val cardShape = RoundedCornerShape(14.dp)
    val rows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("+/-", "0", ".", "="),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_calculator_card")
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
            .border(1.dp, theme.divider, cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("calculator_accordion_header")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = theme.accent),
                    onClick = onToggleExpand,
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(id = R.string.settings_calculator_title),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        color = theme.ivoryText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displayText,
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp,
                        color = theme.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = theme.mutedText,
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {

        // Displej kalkulačky
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.editorFieldBg)
                .border(1.dp, theme.divider, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = expressionLine.ifEmpty { " " },
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = theme.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = displayText,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = 1.5.sp,
                color = theme.ivoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("calculator_display"),
            )
        }

        // Klávesnica kalkulačky 4x5
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowKeys.forEach { key ->
                        val isEquals = key == "="
                        val isOperator = key in listOf("÷", "×", "-", "+", "%")
                        val isClear = key in listOf("C", "⌫")
                        val keyShape = RoundedCornerShape(9.dp)

                        val bg = when {
                            isEquals -> theme.accent.copy(alpha = 0.24f)
                            isOperator -> theme.surfaceTop
                            isClear -> theme.surfaceBottom
                            else -> theme.editorFieldBg
                        }
                        val fg = when {
                            isEquals -> theme.accent
                            isOperator -> theme.accent
                            isClear -> theme.mutedText
                            else -> theme.ivoryText
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("calc_key_$key")
                                .clip(keyShape)
                                .background(bg)
                                .border(
                                    width = if (isEquals) 1.dp else 0.7.dp,
                                    color = if (isEquals) theme.accentMuted else theme.divider,
                                    shape = keyShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = theme.accent),
                                    onClick = { onKeyPress(key) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = key,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = fg,
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }
}
