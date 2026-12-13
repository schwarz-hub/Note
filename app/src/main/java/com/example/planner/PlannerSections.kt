package com.example.planner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.planner.data.CalendarEventEntity
import com.example.planner.data.NoteEntity
import com.example.planner.data.TaskEntity
import com.example.ui.theme.DangerMuted
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Zdieľaný výber farebného štítku pre poznámky aj tasky.
 */
@Composable
fun ColorTagPickerRow(
    selectedColorKey: String,
    onSelectColor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.label_color_tag),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 2.sp,
            color = theme.mutedText,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemColorTags.forEach { tag ->
                val isSelected = tag.key == selectedColorKey
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("color_swatch_${tag.key.lowercase()}")
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, color = tag.color),
                            onClick = { onSelectColor(tag.key) },
                        )
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(tag.color.copy(alpha = if (isSelected) 0.95f else 0.45f))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) theme.ivoryText else tag.color.copy(alpha = 0.7f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = tag.label,
                                tint = theme.obsidianBg,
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
 * Sekcia POZNÁMKY s animovaným prechodom medzi zoznamom poznámok a detailom/editorom.
 */
@Composable
fun NotesSection(
    notes: List<NoteEntity>,
    editingNote: NoteEditorState?,
    onOpenNote: (NoteEntity) -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onChangeReminderTime: (Int, Int, Boolean) -> Unit,
    onQuickReminderMinutes: (Int) -> Unit,
    onSelectSound: (String) -> Unit,
    onPreviewSound: (String) -> Unit,
    onSaveNote: () -> Unit,
    onDeleteNote: () -> Unit,
    onCloseEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = editingNote != null) {
        onCloseEditor()
    }

    AnimatedContent(
        targetState = editingNote != null,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(animationSpec = tween(320)) { width -> width / 2 } +
                    fadeIn(animationSpec = tween(260))) togetherWith
                    (slideOutHorizontally(animationSpec = tween(280)) { width -> -width / 3 } +
                        fadeOut(animationSpec = tween(200)))
            } else {
                (slideInHorizontally(animationSpec = tween(320)) { width -> -width / 2 } +
                    fadeIn(animationSpec = tween(260))) togetherWith
                    (slideOutHorizontally(animationSpec = tween(280)) { width -> width / 2 } +
                        fadeOut(animationSpec = tween(200)))
            }
        },
        label = "notes_list_editor_transition",
        modifier = modifier.fillMaxSize(),
    ) { isEditing ->
        if (isEditing && editingNote != null) {
            NoteEditorView(
                editorState = editingNote,
                onTitleChange = onTitleChange,
                onContentChange = onContentChange,
                onColorChange = onColorChange,
                onToggleReminder = onToggleReminder,
                onChangeReminderTime = onChangeReminderTime,
                onQuickReminderMinutes = onQuickReminderMinutes,
                onSelectSound = onSelectSound,
                onPreviewSound = onPreviewSound,
                onSave = onSaveNote,
                onDelete = onDeleteNote,
                onBack = onCloseEditor,
            )
        } else {
            NotesListView(
                notes = notes,
                onNoteClick = onOpenNote,
            )
        }
    }
}

@Composable
private fun NotesListView(
    notes: List<NoteEntity>,
    onNoteClick: (NoteEntity) -> Unit,
) {
    val theme = LocalPlannerTheme.current

    if (notes.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(id = R.string.empty_notes),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = theme.mutedText,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notes_lazy_list"),
        contentPadding = PaddingValues(top = 6.dp, bottom = 76.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items = notes, key = { it.id }) { note ->
            val tagColor = resolveItemColorTag(note.colorKey).color
            val cardShape = RoundedCornerShape(14.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .testTag("note_card_${note.id}")
                    .clip(cardShape)
                    .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                    .border(1.dp, tagColor.copy(alpha = 0.38f), cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = tagColor),
                        onClick = { onNoteClick(note) },
                    )
                    .padding(end = 14.dp),
            ) {
                // Farebný rozlišovací prúžok na ľavej strane karty poznámky
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(tagColor)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = note.title.uppercase(),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            letterSpacing = 2.sp,
                            color = theme.ivoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatNoteTimestamp(note.updatedAt),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                            color = tagColor.copy(alpha = 0.85f),
                        )
                    }

                    if (note.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = note.content,
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = theme.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val reminderMillis = note.reminderTimeMillis
                    if (reminderMillis != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val reminderTimeFormatted = remember(reminderMillis) {
                            SimpleDateFormat("dd.MM. HH:mm", Locale.ROOT).format(reminderMillis)
                        }
                        val soundOption = findSciFiSound(note.reminderSoundId)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(theme.editorFieldBg)
                                .border(0.8.dp, theme.accentMuted.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "$reminderTimeFormatted · ${soundOption.name}",
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.5.sp,
                                letterSpacing = 1.sp,
                                color = theme.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteEditorView(
    editorState: NoteEditorState,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onChangeReminderTime: (Int, Int, Boolean) -> Unit,
    onQuickReminderMinutes: (Int) -> Unit,
    onSelectSound: (String) -> Unit,
    onPreviewSound: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = LocalPlannerTheme.current
    val isExisting = editorState.noteId != null && editorState.noteId > 0
    val selectedTagColor = resolveItemColorTag(editorState.colorKey).color

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> onToggleReminder(true) },
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = theme.editorFieldBg,
        unfocusedContainerColor = theme.editorFieldBg,
        focusedBorderColor = selectedTagColor,
        unfocusedBorderColor = theme.divider,
        focusedTextColor = theme.ivoryText,
        unfocusedTextColor = theme.ivoryText,
        cursorColor = theme.accent,
        focusedLabelColor = selectedTagColor,
        unfocusedLabelColor = theme.mutedText,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 4.dp)
            .testTag("note_editor_view"),
    ) {
        // Hlavička editora s tlačidlom Späť a Zmazať
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("editor_back_button")
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = theme.accent),
                        onClick = onBack,
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_back_to_list),
                    tint = theme.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.btn_back),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                    color = theme.ivoryText,
                )
            }

            Text(
                text = stringResource(
                    id = if (isExisting) R.string.editor_edit_note else R.string.editor_new_note
                ),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 2.2.sp,
                color = theme.mutedText,
            )

            if (isExisting) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("editor_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.cd_delete_item),
                        tint = DangerMuted,
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        // Rolovateľný obsah editora (text + farba + upozornenie + 20 sci-fi zvukov)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = editorState.title,
                onValueChange = onTitleChange,
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(id = R.string.hint_note_title),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp,
                    )
                },
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input"),
            )

            OutlinedTextField(
                value = editorState.content,
                onValueChange = onContentChange,
                minLines = 3,
                maxLines = 6,
                label = {
                    Text(
                        text = stringResource(id = R.string.hint_note_body),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp,
                    )
                },
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_content_input"),
            )

            // Farebné rozlíšenie poznámky
            ColorTagPickerRow(
                selectedColorKey = editorState.colorKey,
                onSelectColor = onColorChange,
            )

            // Sekcia nastavenia upozornenia a výberu z 20 sci-fi zvukov
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                    .border(
                        width = 1.dp,
                        color = if (editorState.reminderEnabled) theme.accentMuted else theme.divider,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (editorState.reminderEnabled) theme.accent else theme.mutedText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.label_reminder),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            color = theme.ivoryText,
                        )
                    }

                    Switch(
                        checked = editorState.reminderEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleReminder(wantEnable)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = theme.obsidianBg,
                            checkedTrackColor = theme.accent,
                            uncheckedThumbColor = theme.mutedText,
                            uncheckedTrackColor = theme.editorFieldBg,
                        ),
                        modifier = Modifier.testTag("reminder_enable_switch"),
                    )
                }

                AnimatedVisibility(
                    visible = editorState.reminderEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Výber dňa (DNES / ZAJTRA) a rýchle predvoľby (+1 MIN, +5 MIN)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SmallOptionChip(
                                text = stringResource(id = R.string.btn_today),
                                selected = !editorState.reminderTomorrow && editorState.exactReminderMillisOverride == null,
                                onClick = {
                                    onChangeReminderTime(
                                        editorState.reminderHour,
                                        editorState.reminderMinute,
                                        false,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                            SmallOptionChip(
                                text = stringResource(id = R.string.btn_tomorrow),
                                selected = editorState.reminderTomorrow,
                                onClick = {
                                    onChangeReminderTime(
                                        editorState.reminderHour,
                                        editorState.reminderMinute,
                                        true,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                            SmallOptionChip(
                                text = stringResource(id = R.string.label_in_one_min),
                                selected = false,
                                onClick = { onQuickReminderMinutes(1) },
                                modifier = Modifier.weight(1f),
                            )
                            SmallOptionChip(
                                text = stringResource(id = R.string.label_in_five_min),
                                selected = false,
                                onClick = { onQuickReminderMinutes(5) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Časový volič HH : mm
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.editorFieldBg)
                                .border(1.dp, theme.divider, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(id = R.string.label_reminder_time),
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.sp,
                                letterSpacing = 1.6.sp,
                                color = theme.mutedText,
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TimeStepperControl(
                                    valueText = "%02d".format(editorState.reminderHour),
                                    onDecrement = {
                                        val nextH = (editorState.reminderHour + 23) % 24
                                        onChangeReminderTime(
                                            nextH,
                                            editorState.reminderMinute,
                                            editorState.reminderTomorrow,
                                        )
                                    },
                                    onIncrement = {
                                        val nextH = (editorState.reminderHour + 1) % 24
                                        onChangeReminderTime(
                                            nextH,
                                            editorState.reminderMinute,
                                            editorState.reminderTomorrow,
                                        )
                                    },
                                    tagPrefix = "reminder_hour",
                                )

                                Text(
                                    text = ":",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = theme.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )

                                TimeStepperControl(
                                    valueText = "%02d".format(editorState.reminderMinute),
                                    onDecrement = {
                                        val nextM = (editorState.reminderMinute + 59) % 60
                                        onChangeReminderTime(
                                            editorState.reminderHour,
                                            nextM,
                                            editorState.reminderTomorrow,
                                        )
                                    },
                                    onIncrement = {
                                        val nextM = (editorState.reminderMinute + 1) % 60
                                        onChangeReminderTime(
                                            editorState.reminderHour,
                                            nextM,
                                            editorState.reminderTomorrow,
                                        )
                                    },
                                    tagPrefix = "reminder_minute",
                                )
                            }
                        }

                        // Výber z 20 sci-fi zvukov s okamžitým prehraním ukážky
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.label_reminder_sound),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.6.sp,
                                    color = theme.mutedText,
                                )
                                IconButton(
                                    onClick = { onPreviewSound(editorState.reminderSoundId) },
                                    modifier = Modifier.testTag("preview_selected_sound_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(id = R.string.cd_preview_sound),
                                        tint = theme.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 175.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.editorFieldBg)
                                    .border(1.dp, theme.divider, RoundedCornerShape(10.dp)),
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scifi_sounds_list"),
                                    contentPadding = PaddingValues(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(sciFiSoundCatalog, key = { it.id }) { sound ->
                                        val isSoundSelected = sound.id == editorState.reminderSoundId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("scifi_sound_${sound.id}")
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSoundSelected) {
                                                        theme.accent.copy(alpha = 0.16f)
                                                    } else {
                                                        Color.Transparent
                                                    }
                                                )
                                                .border(
                                                    width = if (isSoundSelected) 0.8.dp else 0.dp,
                                                    color = if (isSoundSelected) theme.accentMuted else Color.Transparent,
                                                    shape = RoundedCornerShape(8.dp),
                                                )
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(color = theme.accent),
                                                    onClick = { onSelectSound(sound.id) },
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = sound.name,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 10.sp,
                                                letterSpacing = 1.4.sp,
                                                color = if (isSoundSelected) theme.accent else theme.ivoryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                imageVector = if (isSoundSelected) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (isSoundSelected) theme.accent else Color.Transparent,
                                                modifier = Modifier.size(15.dp),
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

        Spacer(modifier = Modifier.height(10.dp))

        // Tlačidlo Uložiť
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("editor_save_button")
                .clip(RoundedCornerShape(12.dp))
                .background(theme.accent.copy(alpha = 0.14f))
                .border(1.dp, theme.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = theme.accent),
                    onClick = onSave,
                )
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(id = R.string.btn_save),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                color = theme.accent,
            )
        }
    }
}

@Composable
private fun SmallOptionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) theme.accent.copy(alpha = 0.2f) else theme.editorFieldBg)
            .border(
                width = 0.8.dp,
                color = if (selected) theme.accent else theme.divider,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = theme.accent),
                onClick = onClick,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Serif,
            fontSize = 8.5.sp,
            letterSpacing = 1.sp,
            color = if (selected) theme.accent else theme.ivoryText,
            maxLines = 1,
        )
    }
}

@Composable
private fun TimeStepperControl(
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String,
) {
    val theme = LocalPlannerTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onDecrement,
            modifier = Modifier
                .size(34.dp)
                .testTag("${tagPrefix}_dec"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = null,
                tint = theme.mutedText,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = valueText,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            letterSpacing = 1.5.sp,
            color = theme.ivoryText,
            modifier = Modifier.testTag("${tagPrefix}_value"),
        )
        IconButton(
            onClick = onIncrement,
            modifier = Modifier
                .size(34.dp)
                .testTag("${tagPrefix}_inc"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Sekcia TASKY s farebným rozlíšením, animáciou prečiarknutia a možnosťou úpravy tasku aj farby.
 */
@Composable
fun TasksSection(
    tasks: List<TaskEntity>,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onDeleteTask: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current

    if (tasks.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(id = R.string.empty_tasks),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = theme.mutedText,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasks_lazy_list"),
        contentPadding = PaddingValues(top = 6.dp, bottom = 76.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = tasks, key = { it.id }) { task ->
            val tagColor = resolveItemColorTag(task.colorKey).color
            val textColor by animateColorAsState(
                targetValue = if (task.isCompleted) theme.mutedText else theme.ivoryText,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "task_text_color",
            )
            val textAlpha by animateFloatAsState(
                targetValue = if (task.isCompleted) 0.5f else 1f,
                animationSpec = tween(durationMillis = 280),
                label = "task_text_alpha",
            )

            val cardShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .minimumInteractiveComponentSize()
                    .testTag("task_row_${task.id}")
                    .clip(cardShape)
                    .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                    .border(1.dp, tagColor.copy(alpha = 0.34f), cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = tagColor),
                        onClick = { onToggleTask(task) },
                    )
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Farebný indikátor tasku
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(tagColor)
                )

                Checkbox(
                    checked = task.isCompleted,
                    onCheckedChange = { onToggleTask(task) },
                    colors = CheckboxDefaults.colors(
                        checkedColor = tagColor,
                        uncheckedColor = tagColor.copy(alpha = 0.8f),
                        checkmarkColor = theme.obsidianBg,
                    ),
                    modifier = Modifier.testTag("task_checkbox_${task.id}"),
                )

                Text(
                    text = task.title.uppercase(),
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = textColor,
                    textDecoration = if (task.isCompleted) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .alpha(textAlpha)
                        .padding(horizontal = 4.dp),
                )

                IconButton(
                    onClick = { onEditTask(task) },
                    modifier = Modifier.testTag("task_edit_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(id = R.string.cd_edit_task),
                        tint = tagColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp),
                    )
                }

                IconButton(
                    onClick = { onDeleteTask(task.id) },
                    modifier = Modifier.testTag("task_delete_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.cd_delete_item),
                        tint = theme.mutedText.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Sekcia KALENDÁR so slovenskými dňami (PO–NE), aktuálnym mesiacom, meninami
 * a synchronizáciou s Google Kalendárom účtu schwarz@orbis.sk.
 */
@Composable
fun CalendarSection(
    clock: ClockSnapshot,
    monthOffset: Int,
    calendarEvents: List<CalendarEventEntity>,
    syncState: CalendarSyncUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetToday: () -> Unit,
    onSyncGoogleCalendar: (Context) -> Unit,
    onAuthorizationResult: (Context, Intent?) -> Unit,
    onConsumePendingAuthIntent: () -> Unit,
    onDisconnectCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current
    val context = LocalContext.current
    val authLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { result ->
            onAuthorizationResult(context, result.data)
        },
    )

    LaunchedEffect(syncState.pendingIntentSender) {
        val sender = syncState.pendingIntentSender ?: return@LaunchedEffect
        onConsumePendingAuthIntent()
        authLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    val monthModel = remember(monthOffset, clock.currentDay, clock.currentMonth, clock.currentYear) {
        buildCalendarMonth(monthOffset = monthOffset, today = clock)
    }
    var selectedDay by remember(monthModel.month, monthModel.year) {
        mutableStateOf(
            if (monthModel.month == clock.currentMonth && monthModel.year == clock.currentYear) {
                clock.currentDay
            } else {
                1
            }
        )
    }

    val eventsByDay = remember(calendarEvents) {
        calendarEvents.groupBy { it.dayOfMonth }
    }
    val selectedDayEvents = eventsByDay[selectedDay].orEmpty()

    val weekdayHeaders = listOf("PO", "UT", "ST", "ŠT", "PI", "SO", "NE")
    val rows = remember(monthModel.cells) { monthModel.cells.chunked(7) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 10.dp)
            .testTag("calendar_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hlavička mesiaca a navigačné šípky
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier.testTag("calendar_prev_month"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(id = R.string.cd_prev_month),
                    tint = theme.ivoryText,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = monthModel.monthTitle,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    letterSpacing = 2.8.sp,
                    color = theme.ivoryText,
                    modifier = Modifier.testTag("calendar_month_title"),
                )
                if (monthOffset != 0) {
                    Text(
                        text = stringResource(id = R.string.btn_today),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        letterSpacing = 2.sp,
                        color = theme.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onResetToday)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.testTag("calendar_next_month"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(id = R.string.cd_next_month),
                    tint = theme.ivoryText,
                )
            }
        }

        // Dni v týždni PO..NE
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            weekdayHeaders.forEachIndexed { idx, day ->
                Text(
                    text = day,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = if (idx >= 5) theme.accentMuted else theme.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Mriežka dní mesiaca vrátane indikátorov udalostí z Google Kalendára
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    week.forEach { cell ->
                        val isSelected = cell.dayNumber != null && cell.dayNumber == selectedDay
                        val hasEvents = cell.dayNumber != null &&
                            eventsByDay[cell.dayNumber]?.isNotEmpty() == true
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.22f)
                                .clip(CircleShape)
                                .then(
                                    if (cell.dayNumber != null) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = false, color = theme.accent),
                                            onClick = { selectedDay = cell.dayNumber },
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (cell.dayNumber != null) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                cell.isToday -> theme.accent.copy(alpha = 0.22f)
                                                isSelected -> theme.pageCardTop
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = if (cell.isToday) 1.5.dp else if (isSelected) 0.8.dp else 0.dp,
                                            color = when {
                                                cell.isToday -> theme.accent
                                                isSelected -> theme.ivoryText.copy(alpha = 0.45f)
                                                else -> Color.Transparent
                                            },
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = cell.dayNumber.toString(),
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 11.5.sp,
                                            color = when {
                                                cell.isToday -> theme.accent
                                                cell.isWeekend -> theme.ivoryText.copy(alpha = 0.72f)
                                                else -> theme.ivoryText
                                            },
                                        )
                                        if (hasEvents) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.accent)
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

        // Meniny pre vybraný deň
        val selectedNameDay = resolveSlovakNameDay(monthModel.month, selectedDay)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                .border(1.dp, theme.divider, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$selectedDay. ${monthModel.month}. ${monthModel.year}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.6.sp,
                    color = theme.mutedText,
                )
                Text(
                    text = "${stringResource(id = R.string.label_nameday_prefix)} $selectedNameDay",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.6.sp,
                    color = theme.accent,
                )
            }
        }

        // Panel synchronizácie s Google Kalendárom (schwarz@orbis.sk) a zoznam udalostí dňa
        GoogleCalendarSyncCard(
            syncState = syncState,
            selectedDayEvents = selectedDayEvents,
            onSyncClick = { onSyncGoogleCalendar(context) },
            onDisconnectClick = onDisconnectCalendar,
        )
    }
}

@Composable
private fun GoogleCalendarSyncCard(
    syncState: CalendarSyncUiState,
    selectedDayEvents: List<CalendarEventEntity>,
    onSyncClick: () -> Unit,
    onDisconnectClick: () -> Unit,
) {
    val theme = LocalPlannerTheme.current
    val cardShape = RoundedCornerShape(14.dp)
    val isConnected = !syncState.connectedEmail.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("google_calendar_sync_card")
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
            .border(1.dp, if (isConnected) theme.accentMuted.copy(alpha = 0.6f) else theme.divider, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.calendar_google_title),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        color = theme.ivoryText,
                    )
                    val accountLabel = if (isConnected) {
                        stringResource(id = R.string.calendar_connected_as, syncState.connectedEmail.orEmpty().uppercase())
                    } else {
                        stringResource(id = R.string.calendar_target_account, syncState.targetAccountEmail.uppercase())
                    }
                    Text(
                        text = accountLabel,
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.sp,
                        color = theme.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("google_calendar_account_text"),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isConnected) {
                    IconButton(
                        onClick = onDisconnectClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("google_calendar_disconnect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = stringResource(id = R.string.cd_disconnect_calendar),
                            tint = theme.mutedText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("google_calendar_sync_button")
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.accent.copy(alpha = 0.16f))
                        .border(0.8.dp, theme.accentMuted, RoundedCornerShape(8.dp))
                        .clickable(
                            enabled = !syncState.isSyncing,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = theme.accent),
                            onClick = onSyncClick,
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    if (syncState.isSyncing) {
                        CircularProgressIndicator(
                            color = theme.accent,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(13.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = stringResource(id = R.string.cd_sync_calendar),
                            tint = theme.accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(
                            id = if (syncState.isSyncing) {
                                R.string.calendar_syncing
                            } else if (isConnected) {
                                R.string.calendar_btn_sync
                            } else {
                                R.string.calendar_btn_connect
                            }
                        ),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp,
                        color = theme.accent,
                    )
                }
            }
        }

        val lastSync = syncState.lastSyncedAtMillis
        if (lastSync != null) {
            val formattedSync = remember(lastSync) {
                SimpleDateFormat("dd.MM. HH:mm", Locale.ROOT).format(lastSync)
            }
            Text(
                text = stringResource(id = R.string.calendar_synced_at, formattedSync),
                fontFamily = FontFamily.Serif,
                fontSize = 8.sp,
                letterSpacing = 1.2.sp,
                color = theme.mutedText,
            )
        }

        val error = syncState.errorMessage
        if (!error.isNullOrBlank()) {
            Text(
                text = error,
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                lineHeight = 14.sp,
                color = DangerMuted,
                modifier = Modifier.testTag("google_calendar_error_text"),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(theme.divider)
        )

        if (selectedDayEvents.isEmpty()) {
            Text(
                text = stringResource(
                    id = if (isConnected) R.string.calendar_no_events_day else R.string.calendar_not_connected_hint
                ),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 1.2.sp,
                lineHeight = 15.sp,
                color = theme.mutedText,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                selectedDayEvents.forEach { event ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.editorFieldBg)
                            .border(0.8.dp, theme.divider, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(theme.accent)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title.uppercase(),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                letterSpacing = 1.4.sp,
                                color = theme.ivoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subline = buildString {
                                append(event.timeLabel)
                                if (event.location.isNotBlank()) {
                                    append(" · ")
                                    append(event.location)
                                }
                            }
                            Text(
                                text = subline,
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.5.sp,
                                letterSpacing = 1.sp,
                                color = theme.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialógové okno na vytvorenie alebo úpravu úlohy vrátane výberu farebného rozlíšenia.
 */
@Composable
fun TaskFormDialog(
    isEdit: Boolean,
    initialTitle: String,
    initialColorKey: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, colorKey: String) -> Unit,
) {
    val theme = LocalPlannerTheme.current
    var taskText by remember(initialTitle) { mutableStateOf(initialTitle) }
    var selectedColor by remember(initialColorKey) { mutableStateOf(initialColorKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.surfaceMid,
        titleContentColor = theme.ivoryText,
        textContentColor = theme.ivoryText,
        title = {
            Text(
                text = stringResource(id = if (isEdit) R.string.dialog_edit_task else R.string.dialog_new_task),
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                letterSpacing = 2.4.sp,
                color = theme.ivoryText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = taskText,
                    onValueChange = { taskText = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(id = R.string.hint_task_title),
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.sp,
                            letterSpacing = 1.6.sp,
                            color = theme.mutedText,
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = theme.editorFieldBg,
                        unfocusedContainerColor = theme.editorFieldBg,
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.divider,
                        focusedTextColor = theme.ivoryText,
                        unfocusedTextColor = theme.ivoryText,
                        cursorColor = theme.accent,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_dialog_input"),
                )

                ColorTagPickerRow(
                    selectedColorKey = selectedColor,
                    onSelectColor = { selectedColor = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(taskText, selectedColor) },
                enabled = taskText.isNotBlank(),
                modifier = Modifier.testTag("confirm_task_dialog_button"),
            ) {
                Text(
                    text = stringResource(id = if (isEdit) R.string.btn_save else R.string.btn_add),
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp,
                    color = if (taskText.isNotBlank()) theme.accent else theme.mutedText,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_task_dialog_button"),
            ) {
                Text(
                    text = stringResource(id = R.string.btn_cancel),
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp,
                    color = theme.mutedText,
                )
            }
        },
    )
}

/**
 * Dialógové okno zobrazené pri spustení sci-fi upozornenia v reálnom čase.
 */
@Composable
fun SciFiReminderAlertDialog(
    note: NoteEntity,
    onDismiss: () -> Unit,
) {
    val theme = LocalPlannerTheme.current
    val sound = findSciFiSound(note.reminderSoundId)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.surfaceMid,
        titleContentColor = theme.accent,
        textContentColor = theme.ivoryText,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.alert_reminder_title),
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    color = theme.accent,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = note.title.uppercase(),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    color = theme.ivoryText,
                )
                if (note.content.isNotBlank()) {
                    Text(
                        text = note.content,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = theme.mutedText,
                    )
                }
                Text(
                    text = sound.name,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    color = theme.accent,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_reminder_alert_button"),
            ) {
                Text(
                    text = stringResource(id = R.string.btn_dismiss),
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp,
                    color = theme.accent,
                )
            }
        },
    )
}
