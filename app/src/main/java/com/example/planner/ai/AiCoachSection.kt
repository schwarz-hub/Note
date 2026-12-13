package com.example.planner.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.planner.LocalPlannerTheme
import com.example.planner.resolveItemColorTag
import com.example.ui.theme.DangerMuted

/**
 * Sekcia AI KOUČ napojená na Gemini cez Firebase AI Logic.
 * Umožňuje sumarizovať poznámky, pýtať sa asistenta a generovať konkrétne úlohy.
 */
@Composable
fun AiCoachSection(
    uiState: AiCoachUiState,
    notesCount: Int,
    tasksCount: Int,
    notesDigest: String,
    tasksDigest: String,
    onAskStream: (String) -> Unit,
    onGenerateTasks: (String) -> Unit,
    onAddSuggestedTask: (index: Int, title: String, colorKey: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current
    var promptText by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = theme.editorFieldBg,
        unfocusedContainerColor = theme.editorFieldBg,
        focusedBorderColor = theme.accent,
        unfocusedBorderColor = theme.divider,
        focusedTextColor = theme.ivoryText,
        unfocusedTextColor = theme.ivoryText,
        cursorColor = theme.accent,
        focusedLabelColor = theme.accent,
        unfocusedLabelColor = theme.mutedText,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = 6.dp, bottom = 24.dp)
            .testTag("ai_coach_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hlavička AI asistenta
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                .border(1.dp, theme.accentMuted.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.ai_coach_title),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                    color = theme.ivoryText,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.ai_coach_context_summary, notesCount, tasksCount),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 1.2.sp,
                color = theme.mutedText,
            )
        }

        // Rýchle akcie nad poznámkami a úlohami
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiActionChip(
                text = stringResource(id = R.string.ai_action_daily_plan),
                onClick = {
                    val contextPrompt = buildString {
                        append("Vytvor mi stručný denný plán disciplíny na základe mojich poznámok a úloh.\n")
                        if (notesDigest.isNotBlank()) append("Poznámky:\n$notesDigest\n")
                        if (tasksDigest.isNotBlank()) append("Úlohy:\n$tasksDigest")
                    }
                    onAskStream(contextPrompt)
                },
                testTag = "ai_chip_daily_plan",
            )
            AiActionChip(
                text = stringResource(id = R.string.ai_action_summarize_notes),
                onClick = {
                    val summaryPrompt = if (notesDigest.isNotBlank()) {
                        "Zhrň moje poznámky do 3 kľúčových bodov:\n$notesDigest"
                    } else {
                        "Daj mi 3 praktické návyky pre sústredený deň bez prokrastinácie."
                    }
                    onAskStream(summaryPrompt)
                },
                testTag = "ai_chip_summarize_notes",
            )
            AiActionChip(
                text = stringResource(id = R.string.ai_action_extract_tasks),
                onClick = {
                    val goal = promptText.trim().ifEmpty {
                        notesDigest.ifBlank { "Zlepšiť dennú disciplínu a fokus" }
                    }
                    onGenerateTasks(goal)
                },
                testTag = "ai_chip_generate_tasks",
            )
        }

        // Zadávacie pole pre vlastný prompt
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                minLines = 1,
                maxLines = 3,
                label = {
                    Text(
                        text = stringResource(id = R.string.ai_prompt_hint),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                    )
                },
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
            )

            IconButton(
                onClick = {
                    if (promptText.isNotBlank()) {
                        onAskStream(promptText)
                    }
                },
                enabled = promptText.isNotBlank() && uiState !is AiCoachUiState.Loading,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_send_button")
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.accent.copy(alpha = 0.16f))
                    .border(1.dp, theme.accentMuted, RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(id = R.string.cd_ai_send),
                    tint = theme.accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Tlačidlo pre štruktúrované vygenerovanie úloh z promptu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("ai_generate_tasks_button")
                .clip(RoundedCornerShape(10.dp))
                .background(theme.editorFieldBg)
                .border(0.9.dp, theme.divider, RoundedCornerShape(10.dp))
                .clickable(
                    enabled = uiState !is AiCoachUiState.Loading,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = theme.accent),
                    onClick = {
                        val goal = promptText.trim().ifEmpty {
                            notesDigest.ifBlank { "Zorganizovať si dnešné pracovné a osobné priority" }
                        }
                        onGenerateTasks(goal)
                    },
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.ai_btn_generate_tasks),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.6.sp,
                    color = theme.ivoryText,
                )
            }
        }

        // Výstupná karta stavu Gemini
        when (uiState) {
            AiCoachUiState.Idle -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.editorFieldBg)
                        .border(0.8.dp, theme.divider, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.ai_idle_hint),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                        color = theme.mutedText,
                    )
                }
            }

            AiCoachUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.editorFieldBg)
                        .border(1.dp, theme.accentMuted.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                        .testTag("ai_loading_card"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = theme.accent,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(id = R.string.ai_loading_text),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        color = theme.accent,
                    )
                }
            }

            is AiCoachUiState.Streaming -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                        .border(1.dp, theme.accentMuted.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .testTag("ai_response_card"),
                ) {
                    Text(
                        text = uiState.text,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = theme.ivoryText,
                    )
                }
            }

            is AiCoachUiState.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                        .border(1.dp, theme.accentMuted.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .testTag("ai_response_card"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = uiState.text,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = theme.ivoryText,
                    )

                    if (uiState.suggestedTasks.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.8.dp)
                                .background(theme.divider)
                        )
                        uiState.suggestedTasks.forEachIndexed { idx, task ->
                            val tagColor = resolveItemColorTag(task.colorKey).color
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_suggested_task_$idx")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.editorFieldBg)
                                    .border(0.8.dp, tagColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable(
                                        enabled = !task.added,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = tagColor),
                                        onClick = { onAddSuggestedTask(idx, task.title, task.colorKey) },
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = task.title.uppercase(),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp,
                                    color = theme.ivoryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (task.added) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (task.added) tagColor else theme.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            is AiCoachUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.editorFieldBg)
                        .border(1.dp, DangerMuted.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .testTag("ai_error_card"),
                ) {
                    Text(
                        text = uiState.message,
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = DangerMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiActionChip(
    text: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val theme = LocalPlannerTheme.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(9.dp))
            .background(theme.editorFieldBg)
            .border(0.8.dp, theme.accentMuted.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = theme.accent),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 1.3.sp,
            color = theme.accent,
        )
    }
}
