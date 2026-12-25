package com.spiderbiggen.tazza.presentation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.beans.BeanFormScreen
import com.spiderbiggen.tazza.presentation.catalog.AddToCatalogScreen
import com.spiderbiggen.tazza.presentation.catalog.CatalogFormScreen
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.catalog.CatalogType
import com.spiderbiggen.tazza.presentation.imports.ShopImportScreen
import com.spiderbiggen.tazza.presentation.navigation.AddToCatalogKey
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.navigation.ShopImportKey
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What opens to add something of this [type], which is a choice when that can be anything. */
internal fun addKey(type: CatalogType): NavKey =
    when (type) {
        CatalogType.All -> AddToCatalogKey
        CatalogType.Beans -> BeanFormKey()
        CatalogType.Roasters -> CatalogFormKey(CatalogKind.Roaster, newId(), isNew = true)
        CatalogType.Grinders -> CatalogFormKey(CatalogKind.Grinder, newId(), isNew = true)
        CatalogType.Brewers -> CatalogFormKey(CatalogKind.Brewer, newId(), isNew = true)
    }

/** Adding to and changing the shared catalog. Beans have a form of their own. */
internal fun EntryProviderScope<NavKey>.catalogFormEntries(navigator: Navigator) {
    entry<AddToCatalogKey> {
        AddToCatalogScreen(
            onBack = navigator::goBack,
            onAddBean = { navigator.open(AddToCatalogKey, BeanFormKey()) },
            onAdd = {
                navigator.open(AddToCatalogKey, CatalogFormKey(it, newId(), isNew = true))
            },
            onImport = { navigator.open(AddToCatalogKey, ShopImportKey) },
        )
    }
    entry<ShopImportKey> {
        ShopImportScreen(
            viewModel = koinViewModel(),
            onBack = navigator::goBack,
            onLogin = { navigator.open(ShopImportKey, LoginKey()) },
            onDone = {
                navigator.close(ShopImportKey)
                navigator.close(AddToCatalogKey)
            },
        )
    }
    entry<CatalogFormKey> { key ->
        CatalogFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onDone = {
                navigator.close(key)
                navigator.close(AddToCatalogKey)
            },
        )
    }
}

/** The form for a bean. [onSaved] runs after it closed. */
internal fun EntryProviderScope<NavKey>.beanFormEntry(
    navigator: Navigator,
    onSaved: (BeanFormKey, BeanId) -> Unit,
) {
    entry<BeanFormKey> { key ->
        BeanFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onSaved = {
                navigator.close(key)
                navigator.close(AddToCatalogKey)
                onSaved(key, it)
            },
            onDeleted = {
                navigator.close(key)
                key.id?.let { navigator.close(BeanDetailKey(it)) }
            },
        )
    }
}
