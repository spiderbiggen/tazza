package com.spiderbiggen.tazza.presentation.components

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme

/**
 * App bar and content of a screen, centred at a limited width on wide windows. It stays above the
 * keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TazzaScreen(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Scaffold(
            modifier = Modifier.widthIn(max = 640.dp).imePadding(),
            topBar = {
                TopAppBar(title = title, navigationIcon = navigationIcon, actions = actions)
            },
            bottomBar = bottomBar,
            content = content,
        )
    }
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
