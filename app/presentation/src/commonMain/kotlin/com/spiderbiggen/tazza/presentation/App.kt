package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BeanListKey
import com.spiderbiggen.tazza.presentation.navigation.navConfiguration

@Composable
fun App() {
    TazzaTheme {
        Surface(Modifier.fillMaxSize()) {
            val backStack = rememberNavBackStack(navConfiguration, BeanListKey)
            NavDisplay(
                backStack = backStack,
                onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                entryProvider =
                    entryProvider {
                        entry<BeanListKey> {
                            LazyColumn(Modifier.safeDrawingPadding()) {
                                items(100) {
                                    Text(
                                        "Row $it",
                                        Modifier.fillMaxWidth()
                                            .clickable { backStack.add(BeanDetailKey("$it")) }
                                            .padding(16.dp),
                                    )
                                }
                            }
                        }
                        entry<BeanDetailKey> { key ->
                            Column(Modifier.safeDrawingPadding()) {
                                Button(onClick = { backStack.removeLastOrNull() }) { Text("Up") }
                                Text("Detail ${key.id}")
                            }
                        }
                    },
            )
        }
    }
}
