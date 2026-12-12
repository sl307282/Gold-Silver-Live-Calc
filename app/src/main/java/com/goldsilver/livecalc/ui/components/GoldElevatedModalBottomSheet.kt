package com.goldsilver.livecalc.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal

@Stable
class RootBottomSheetHostState {
    var isVisible by mutableStateOf(false)
        private set

    var currentContent by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set

    private var onDismissCallback: (() -> Unit)? = null

    fun show(
        onDismiss: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        onDismissCallback = onDismiss
        currentContent = content
        isVisible = true
    }

    fun dismiss() {
        if (isVisible) {
            isVisible = false
            onDismissCallback?.invoke()
            onDismissCallback = null
        }
    }

    internal fun onExitAnimationFinished() {
        if (!isVisible) {
            currentContent = null
        }
    }
}

val LocalRootBottomSheetHost = staticCompositionLocalOf<RootBottomSheetHostState?> { null }
val LocalRootBottomSheetVisible = staticCompositionLocalOf { true }

/**
 * Renders [backgroundContent] inside a single root [Box] with a synchronized,
 * same-frame backdrop blur, translucent scrim, and bottom-aligned sliding sheet overlay
 * so there is no separate DialogWindow creation delay.
 */
@Composable
fun RootBottomSheetOverlayHost(
    hostState: RootBottomSheetHostState,
    modifier: Modifier = Modifier,
    backgroundContent: @Composable () -> Unit
) {
    BackHandler(enabled = hostState.isVisible) {
        hostState.dismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Background Content Layer (single-pass static blur in exact same frame)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hostState.isVisible) {
                        Modifier.blur(6.dp)
                    } else {
                        Modifier
                    }
                )
        ) {
            backgroundContent()
        }

        // 2. Synchronized Translucent Scrim
        AnimatedVisibility(
            visible = hostState.isVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            val scrimInteractionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF09090B).copy(alpha = 0.42f))
                    .clickable(
                        indication = null,
                        interactionSource = scrimInteractionSource
                    ) {
                        hostState.dismiss()
                    }
            )
        }

        // 3. Silky-Smooth In-Screen Bottom Sheet Slide-Up
        AnimatedVisibility(
            visible = hostState.isVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding(),
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(durationMillis = 210, easing = FastOutLinearInEasing)
            ) + fadeOut(tween(150))
        ) {
            DisposableEffect(Unit) {
                onDispose {
                    hostState.onExitAnimationFinished()
                }
            }

            CompositionLocalProvider(LocalRootBottomSheetVisible provides hostState.isVisible) {
                hostState.currentContent?.invoke()
            }
        }
    }
}

@Composable
fun GoldElevatedModalBottomSheet(
    onDismiss: () -> Unit,
    contentSpacing: Dp = 14.dp,
    headerContent: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetShape = remember { RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp) }
    val dragHandleShape = remember { RoundedCornerShape(50) }
    val sheetContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF1D1C22) else DarkSurface
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val topGoldRimBrush = remember(isSystemDarkThemeGlobal, goldAccent) {
        Brush.horizontalGradient(
            colors = listOf(
                goldAccent.copy(alpha = 0.15f),
                goldAccent.copy(alpha = 0.45f),
                goldAccent.copy(alpha = 0.15f)
            )
        )
    }
    val topGoldRimBorder = remember(isSystemDarkThemeGlobal, topGoldRimBrush) {
        BorderStroke(1.dp, topGoldRimBrush)
    }
    val scrollState = rememberScrollState()
    val cardInteractionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(sheetShape)
            .background(sheetContainerColor)
            .border(
                border = topGoldRimBorder,
                shape = sheetShape
            )
            // Consume clicks on the sheet surface so taps never pass through to the scrim behind it
            .clickable(
                indication = null,
                interactionSource = cardInteractionSource
            ) {}
            .navigationBarsPadding()
    ) {
        // Centered sleek gold-tinted pill drag handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(dragHandleShape)
                    .background(goldAccent.copy(alpha = 0.45f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(contentSpacing)
        ) {
            // Sheet Header with crisp circular close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    content = headerContent
                )

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f)
                            else Color.Black.copy(alpha = 0.06f)
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_cd),
                        tint = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            content()
        }
    }
}
