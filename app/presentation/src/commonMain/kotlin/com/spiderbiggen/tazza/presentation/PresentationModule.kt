package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.usecases.Brewing
import com.spiderbiggen.tazza.domain.usecases.GetBagDetail
import com.spiderbiggen.tazza.domain.usecases.GetBagDetailFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBags
import com.spiderbiggen.tazza.domain.usecases.GetBagsFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBeanBrews
import com.spiderbiggen.tazza.domain.usecases.GetBeanBrewsFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetailFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBeans
import com.spiderbiggen.tazza.domain.usecases.GetBeansFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBrewStart
import com.spiderbiggen.tazza.domain.usecases.GetBrewStartFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetCatalog
import com.spiderbiggen.tazza.domain.usecases.GetCatalogFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetGear
import com.spiderbiggen.tazza.domain.usecases.GetGearFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetHome
import com.spiderbiggen.tazza.domain.usecases.GetHomeFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetRecipeBook
import com.spiderbiggen.tazza.domain.usecases.GetRecipeBookFromRepositories
import com.spiderbiggen.tazza.domain.usecases.SaveBean
import com.spiderbiggen.tazza.domain.usecases.SaveBeanToRepositories
import com.spiderbiggen.tazza.presentation.account.AccountViewModel
import com.spiderbiggen.tazza.presentation.account.MapAccountUiState
import com.spiderbiggen.tazza.presentation.admin.AdminAccessViewModel
import com.spiderbiggen.tazza.presentation.admin.MapAdminAccess
import com.spiderbiggen.tazza.presentation.bags.BagDetailViewModel
import com.spiderbiggen.tazza.presentation.bags.BagFormViewModel
import com.spiderbiggen.tazza.presentation.bags.BagListViewModel
import com.spiderbiggen.tazza.presentation.bags.MapBagDetailUiState
import com.spiderbiggen.tazza.presentation.bags.MapBagFormUiState
import com.spiderbiggen.tazza.presentation.bags.MapBagListUiState
import com.spiderbiggen.tazza.presentation.beans.BeanChoices
import com.spiderbiggen.tazza.presentation.beans.BeanDetailViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanFormViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanStore
import com.spiderbiggen.tazza.presentation.beans.MapBeanDetailUiState
import com.spiderbiggen.tazza.presentation.beans.MapBeanFormUiState
import com.spiderbiggen.tazza.presentation.brews.BrewDetailViewModel
import com.spiderbiggen.tazza.presentation.brews.BrewSource
import com.spiderbiggen.tazza.presentation.brews.LogBrewViewModel
import com.spiderbiggen.tazza.presentation.brews.MapBrewDetailUiState
import com.spiderbiggen.tazza.presentation.brews.MapBrewsUiState
import com.spiderbiggen.tazza.presentation.brews.MapLogBrewUiState
import com.spiderbiggen.tazza.presentation.catalog.BrewerModelStore
import com.spiderbiggen.tazza.presentation.catalog.CatalogFormViewModel
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.catalog.CatalogViewModel
import com.spiderbiggen.tazza.presentation.catalog.GrinderModelStore
import com.spiderbiggen.tazza.presentation.catalog.MapCatalogFormUiState
import com.spiderbiggen.tazza.presentation.catalog.MapCatalogUiState
import com.spiderbiggen.tazza.presentation.catalog.RoasterStore
import com.spiderbiggen.tazza.presentation.gear.BrewerStore
import com.spiderbiggen.tazza.presentation.gear.GearFormViewModel
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.gear.GearViewModel
import com.spiderbiggen.tazza.presentation.gear.GrindSettingsViewModel
import com.spiderbiggen.tazza.presentation.gear.GrinderStore
import com.spiderbiggen.tazza.presentation.gear.MapGearFormUiState
import com.spiderbiggen.tazza.presentation.gear.MapGearUiState
import com.spiderbiggen.tazza.presentation.gear.MapGrindSettingsUiState
import com.spiderbiggen.tazza.presentation.home.HomeViewModel
import com.spiderbiggen.tazza.presentation.home.MapHomeUiState
import com.spiderbiggen.tazza.presentation.imports.MapShopImportUiState
import com.spiderbiggen.tazza.presentation.imports.ShopImportViewModel
import com.spiderbiggen.tazza.presentation.login.LoginViewModel
import com.spiderbiggen.tazza.presentation.login.MapLoginUiState
import com.spiderbiggen.tazza.presentation.navigation.BagFormKey
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.navigation.BrewDetailKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.navigation.GrindSettingsKey
import com.spiderbiggen.tazza.presentation.navigation.LogBrewKey
import com.spiderbiggen.tazza.presentation.navigation.MethodFormKey
import com.spiderbiggen.tazza.presentation.navigation.RecipeFormKey
import com.spiderbiggen.tazza.presentation.offline.OfflineNoticeViewModel
import com.spiderbiggen.tazza.presentation.recipes.MapMethodFormUiState
import com.spiderbiggen.tazza.presentation.recipes.MapRecipeFormUiState
import com.spiderbiggen.tazza.presentation.recipes.MapRecipeListUiState
import com.spiderbiggen.tazza.presentation.recipes.MethodFormViewModel
import com.spiderbiggen.tazza.presentation.recipes.RecipeFormViewModel
import com.spiderbiggen.tazza.presentation.recipes.RecipeListViewModel
import com.spiderbiggen.tazza.presentation.timer.MapTimerState
import com.spiderbiggen.tazza.presentation.timer.TimerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** What works out the state of each screen from what its view model knows. */
private val mappers = module {
    factory { MapAccountUiState() }
    factory { MapAdminAccess() }
    factory { MapBagDetailUiState() }
    factory { MapBagFormUiState() }
    factory { MapBagListUiState() }
    factory { MapBeanDetailUiState() }
    factory { MapBeanFormUiState() }
    factory { MapBrewDetailUiState() }
    factory { MapBrewsUiState() }
    factory { MapCatalogFormUiState() }
    factory { MapCatalogUiState() }
    factory { MapGearFormUiState() }
    factory { MapGearUiState() }
    factory { MapGrindSettingsUiState() }
    factory { MapHomeUiState() }
    factory { MapLogBrewUiState() }
    factory { MapLoginUiState() }
    factory { MapMethodFormUiState() }
    factory { MapRecipeFormUiState() }
    factory { MapRecipeListUiState() }
    factory { MapShopImportUiState() }
    factory { MapTimerState() }
}

/**
 * Koin module with the use cases and view models of the screens. The entry point must also load a
 * module that binds the `:domain` repository interfaces and the Coil components that load a photo,
 * and one with the [DeviceName].
 */
val presentationModule = module {
    includes(mappers)
    factory<GetBeans> { GetBeansFromRepositories(get(), get()) }
    factory<GetCatalog> {
        GetCatalogFromRepositories(get(), get(), get(), get(), get())
    }
    factory<GetBeanDetail> { GetBeanDetailFromRepositories(get(), get(), get()) }
    factory<GetBeanBrews> { GetBeanBrewsFromRepositories(get(), get(), get()) }
    factory<GetBrewStart> {
        GetBrewStartFromRepositories(get(), get(), get(), get(), get())
    }
    factory<GetBags> { GetBagsFromRepositories(get(), get(), get()) }
    factory<GetBagDetail> { GetBagDetailFromRepositories(get(), get(), get(), get()) }
    factory<GetGear> { GetGearFromRepositories(get(), get()) }
    factory { Brewing(get(), get(), get(), get()) }
    factory<GetHome> { GetHomeFromRepositories(get(), get(), get(), get()) }
    factory<GetRecipeBook> { GetRecipeBookFromRepositories(get(), get(), get(), get()) }
    factory<SaveBean> { SaveBeanToRepositories(get(), get()) }
    viewModel { HomeViewModel(get(), get(), get(), get()) }
    viewModel { CatalogViewModel(get(), get(), get(), get(), get(), get()) }
    factory { BeanStore(get(), get(), get(), get()) }
    viewModel { (key: BeanFormKey) ->
        BeanFormViewModel(key, get(), BeanChoices(get(), get(), get()), get(), get(), get())
    }
    viewModel { (id: BeanId) -> BeanDetailViewModel(id, get(), get(), get(), get(), get(), get()) }
    viewModel { (key: LogBrewKey) ->
        val source = BrewSource(key.beanId, key.bagId, key.plan, key.brewId)
        LogBrewViewModel(source, get(), get(), get(), get(), get())
    }
    viewModel { (key: BrewDetailKey) ->
        BrewDetailViewModel(key.beanId, key.brewId, get(), get())
    }
    viewModel { TimerViewModel(get(), get()) }
    viewModel { BagListViewModel(get(), get(), get()) }
    viewModel { (id: BagId) -> BagDetailViewModel(id, get(), get(), get()) }
    viewModel { (key: BagFormKey) ->
        BagFormViewModel(key.beanId, key.bagId, get(), get(), get(), get(), get())
    }
    viewModel { GearViewModel(get(), get(), get()) }
    viewModel { (key: GearFormKey) ->
        val store =
            when (key.kind) {
                GearKind.Grinder -> GrinderStore(get())
                GearKind.Brewer -> BrewerStore(get())
            }
        GearFormViewModel(key, store, get(), get(), get(), get())
    }
    viewModel { (key: GrindSettingsKey) ->
        GrindSettingsViewModel(key.id, get(), get(), get(), get(), get())
    }
    viewModel { RecipeListViewModel(get(), get()) }
    viewModel { (key: MethodFormKey) -> MethodFormViewModel(key, get(), get(), get(), get()) }
    viewModel { (key: RecipeFormKey) ->
        RecipeFormViewModel(key, get(), get(), get(), get(), get())
    }
    viewModel { (key: CatalogFormKey) ->
        val store =
            when (key.kind) {
                CatalogKind.Roaster -> RoasterStore(get(), get())
                CatalogKind.Grinder -> GrinderModelStore(get(), get())
                CatalogKind.Brewer -> BrewerModelStore(get(), get())
            }
        CatalogFormViewModel(key, store, get(), get(), get(), get())
    }
    viewModel { ShopImportViewModel(get(), get(), get(), get()) }
    viewModel { OfflineNoticeViewModel(get()) }
    viewModel { AccountViewModel(get(), get(), get(), get()) }
    viewModel { AdminAccessViewModel(get(), get()) }
    viewModel { LoginViewModel(get(), get(), get(), get()) }
}
