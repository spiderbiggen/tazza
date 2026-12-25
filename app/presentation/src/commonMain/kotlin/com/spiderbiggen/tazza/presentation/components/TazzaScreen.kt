package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Wide enough for a form or one column of text. */
internal val ReadableWidth = 640.dp

/**
 * App bar and content of a screen, centred and at most [maxWidth] wide. It stays above the
 * keyboard. With [onBack] it has a button to go back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TazzaScreen(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    maxWidth: Dp = ReadableWidth,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    // The background is also beside the content, where another screen may move below this one.
    Box(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Scaffold(
            modifier = Modifier.widthIn(max = maxWidth).imePadding(),
            topBar = {
                TopAppBar(
                    title = title,
                    navigationIcon = {
                        onBack?.let { TazzaBackButton(it, stringResource(Res.string.go_back)) }
                    },
                    actions = actions,
                )
            },
            bottomBar = bottomBar,
            content = content,
        )
    }
}

/** The [title] of a [TazzaScreen], when that says what the screen is. */
@Composable
internal fun ScreenTitle(title: StringResource) {
    Text(stringResource(title), Modifier.semantics { heading() })
}

/** The main action of a screen, for the bottom bar of [TazzaScreen], in line with its content. */
@Composable
internal fun BottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(sides))
            .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.sm),
        content = content,
    )
}
