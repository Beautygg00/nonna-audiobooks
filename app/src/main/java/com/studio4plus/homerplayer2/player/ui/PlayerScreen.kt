/*
 * MIT License
 *
 * Copyright (c) 2026 Marcin Simonides
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.studio4plus.homerplayer2.player.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studio4plus.homerplayer2.R
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private const val OPEN_SETTINGS_HOLD_MS = 5_000L
private const val RESTART_BOOK_HOLD_MS = 4_000L

private val ColorPlay = Color(0xFF00D65B)
private val ColorStop = Color(0xFFD50000)
private val ColorBooks = Color(0xFFFFD600)
private val ColorBack = Color(0xFF6EC6FF)

@Composable
fun PlayerRoute(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner.lifecycle) {
        lifecycleOwner.lifecycle.addObserver(viewModel)
        onDispose { lifecycleOwner.lifecycle.removeObserver(viewModel) }
    }
    val viewState = viewModel.viewState.collectAsStateWithLifecycle().value
    KeepScreenOn(viewState is PlayerViewModel.ViewState.Playing)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
            .padding(16.dp)
    ) {
        when (viewState) {
            is PlayerViewModel.ViewState.Initializing -> Unit
            is PlayerViewModel.ViewState.NoBooks -> NoBooksScreen()
            is PlayerViewModel.ViewState.ChooseBook ->
                ChooseBookScreen(
                    title = viewState.title,
                    progressPercent = viewState.progressPercent,
                    onPlay = viewModel::onPlay,
                    onPrevious = viewModel::onPreviousBook,
                    onNext = viewModel::onNextBook,
                )
            is PlayerViewModel.ViewState.Playing ->
                PlayingScreen(
                    onStop = viewModel::onStop,
                    onSeekBack = viewModel::onSeekBack,
                    onRestart = viewModel::onRestartBook,
                    onOtherBooks = viewModel::onOtherBooks,
                )
        }
        // Not available during playback: it would take a corner of the stop button.
        if (viewState !is PlayerViewModel.ViewState.Playing) HiddenSettingsCorner(onOpenSettings)
    }
}

@Composable
private fun ChooseBookScreen(
    title: String,
    progressPercent: Int,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            Modifier.fillMaxWidth().weight(0.30f).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BigText(
                title,
                color = Color.White,
                maxFontSize = 96.sp,
                maxLines = 2,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            BigText(
                stringResource(R.string.progress_percent, progressPercent),
                color = ColorBooks,
                maxFontSize = 96.sp,
                maxLines = 1,
                modifier = Modifier.width(240.dp).fillMaxHeight(),
            )
        }
        BigButton(
            text = stringResource(R.string.button_listen),
            icon = R.drawable.icon_play_arrow,
            color = ColorPlay,
            contentColor = Color.Black,
            iconSize = 160.dp,
            fontSize = 88.sp,
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth().weight(0.42f),
        )
        Row(
            Modifier.fillMaxWidth().weight(0.28f),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            BigButton(
                text = stringResource(R.string.button_previous_book),
                icon = R.drawable.icon_skip_left,
                color = ColorBooks,
                contentColor = Color.Black,
                onClick = onPrevious,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            BigButton(
                text = stringResource(R.string.button_next_book),
                icon = R.drawable.icon_skip_right,
                iconAtEnd = true,
                color = ColorBooks,
                contentColor = Color.Black,
                onClick = onNext,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun PlayingScreen(
    onStop: () -> Unit,
    onSeekBack: () -> Unit,
    onRestart: () -> Unit,
    onOtherBooks: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BigButton(
            text = stringResource(R.string.button_stop),
            icon = R.drawable.icon_stop,
            color = ColorStop,
            contentColor = Color.White,
            iconSize = 240.dp,
            fontSize = 128.sp,
            onClick = onStop,
            modifier = Modifier.fillMaxWidth().weight(0.72f),
        )
        Row(
            Modifier.fillMaxWidth().weight(0.28f),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            BigButton(
                text = stringResource(R.string.button_back),
                icon = R.drawable.icon_replay,
                color = ColorBack,
                contentColor = Color.Black,
                onClick = onSeekBack,
                onHold = onRestart,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            BigButton(
                text = stringResource(R.string.button_other_books),
                icon = R.drawable.icon_library_music,
                color = ColorBooks,
                contentColor = Color.Black,
                onClick = onOtherBooks,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun NoBooksScreen() {
    BigText(
        stringResource(R.string.voice_no_books),
        color = Color.White,
        maxFontSize = 72.sp,
        maxLines = 4,
        modifier = Modifier.fillMaxSize().padding(72.dp),
    )
}

@Composable
private fun BigButton(
    text: String,
    @DrawableRes icon: Int,
    color: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 96.dp,
    fontSize: TextUnit = 60.sp,
    iconAtEnd: Boolean = false,
    onHold: (() -> Unit)? = null,
) {
    val iconContent: @Composable () -> Unit = {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(color)
            .then(
                if (onHold == null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.tapOrHold(onClick, onHold)
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!iconAtEnd) {
            iconContent()
            Spacer(Modifier.width(8.dp))
        }
        BigText(
            text,
            color = contentColor,
            maxFontSize = fontSize,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (iconAtEnd) {
            Spacer(Modifier.width(8.dp))
            iconContent()
        }
    }
}

@Composable
private fun BigText(
    text: String,
    color: Color,
    maxFontSize: TextUnit,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(
            text,
            style = TextStyle(
                color = color,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = maxFontSize),
        )
    }
}

/** The button gets darker from left to right while it's held, [onHold] is called when it's full. */
@Composable
private fun Modifier.tapOrHold(onClick: () -> Unit, onHold: () -> Unit): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnHold by rememberUpdatedState(onHold)
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    return this
        .drawBehind {
            drawRect(Color.Black.copy(alpha = 0.35f), size = size.copy(width = size.width * fill.value))
        }
        .semantics {
            role = Role.Button
            onClick {
                currentOnClick()
                true
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                val holdMs = RESTART_BOOK_HOLD_MS.toInt()
                val animation = scope.launch { fill.animateTo(1f, tween(holdMs, easing = LinearEasing)) }
                var isReleased = false
                val up = withTimeoutOrNull(RESTART_BOOK_HOLD_MS) {
                    waitForUpOrCancellation().also { isReleased = true }
                }
                animation.cancel()
                scope.launch { fill.snapTo(0f) }
                when {
                    !isReleased -> currentOnHold()
                    up != null -> currentOnClick()
                }
            }
        }
}

/** Invisible area for the caretaker: hold the top right corner for 5 seconds. */
@Composable
private fun BoxScope.HiddenSettingsCorner(onOpenSettings: () -> Unit) {
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .size(120.dp)
            .testTag("settings_corner")
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    var isReleased = false
                    withTimeoutOrNull(OPEN_SETTINGS_HOLD_MS) {
                        waitForUpOrCancellation()
                        isReleased = true
                    }
                    if (!isReleased) currentOnOpenSettings()
                }
            }
    )
}

@Composable
private fun KeepScreenOn(isEnabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isEnabled) {
        view.keepScreenOn = isEnabled
        onDispose { view.keepScreenOn = false }
    }
}

@Preview(widthDp = 1280, heightDp = 752, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PreviewChooseBook() {
    ChooseBookScreen("I promessi sposi", 37, {}, {}, {})
}

@Preview(widthDp = 1280, heightDp = 752, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PreviewPlaying() {
    PlayingScreen({}, {}, {}, {})
}
