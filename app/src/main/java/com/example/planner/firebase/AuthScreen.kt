package com.example.planner.firebase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.planner.LeatherNotebookContainer
import com.example.planner.LocalPlannerTheme
import com.example.ui.theme.DangerMuted

/**
 * Prihlasovacia obrazovka v dizajne tmavého koženého zápisníka.
 * Spustí tiché prihlásenie pri štarte a poskytuje povinné interaktívne tlačidlo Google Sign-In.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalPlannerTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isAutoChecking by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAutoChecking = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAutoChecking = false
            },
            scope = scope,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.obsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("auth_screen"),
        contentAlignment = Alignment.Center,
    ) {
        LeatherNotebookContainer(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(id = R.string.app_name).uppercase(),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        letterSpacing = 5.sp,
                        color = theme.ivoryText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(id = R.string.auth_subtitle),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 2.6.sp,
                        color = theme.accent,
                        textAlign = TextAlign.Center,
                    )
                }

                // Stredná kožená karta s popisom cloudovej synchronizácie a Gemini AI
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_screen_card")
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(theme.pageCardTop, theme.pageCardBottom)))
                        .border(1.dp, theme.divider, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AuthFeatureRow(
                        icon = Icons.Rounded.CloudDone,
                        title = stringResource(id = R.string.auth_feature_cloud_title),
                        subtitle = stringResource(id = R.string.auth_feature_cloud_desc),
                    )
                    AuthFeatureRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(id = R.string.auth_feature_ai_title),
                        subtitle = stringResource(id = R.string.auth_feature_ai_desc),
                    )
                    AuthFeatureRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(id = R.string.auth_feature_security_title),
                        subtitle = stringResource(id = R.string.auth_feature_security_desc),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.sp,
                            color = DangerMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(bottom = 10.dp)
                                .testTag("auth_error_text"),
                        )
                    }

                    val buttonBusy = isLoading || isAutoChecking
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("google_sign_in_button")
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.accent.copy(alpha = if (buttonBusy) 0.12f else 0.18f))
                            .border(1.dp, theme.accent.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                            .clickable(
                                enabled = !buttonBusy,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = theme.accent),
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                        },
                                    )
                                },
                            )
                            .padding(vertical = 14.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (buttonBusy) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = theme.accent,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(id = R.string.auth_signing_in),
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    letterSpacing = 2.sp,
                                    color = theme.accent,
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(id = R.string.auth_btn_google_signin),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 2.4.sp,
                                color = theme.accent,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(id = R.string.auth_footer_note),
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.4.sp,
                        color = theme.mutedText,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    val theme = LocalPlannerTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(theme.editorFieldBg)
                .border(0.8.dp, theme.accentMuted.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp,
                letterSpacing = 1.6.sp,
                color = theme.ivoryText,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = theme.mutedText,
            )
        }
    }
}
