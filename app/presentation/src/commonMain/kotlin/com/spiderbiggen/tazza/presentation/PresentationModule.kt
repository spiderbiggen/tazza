package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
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
import com.spiderbiggen.tazza.presentation.admin.AdminAccessViewModel
import com.spiderbiggen.tazza.presentation.bags.BagDetailViewModel
import com.spiderbiggen.tazza.presentation.bags.BagFormViewModel
import com.spiderbiggen.tazza.presentation.bags.BagListViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanChoices
import com.spiderbiggen.tazza.presentation.beans.BeanDetailViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanFormViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanStore
import com.spiderbiggen.tazza.presentation.brews.BrewDetailViewModel
import com.spiderbiggen.tazza.presentation.brews.BrewSource
import com.spiderbiggen.tazza.presentation.brews.LogBrewViewModel
import com.spiderbiggen.tazza.presentation.catalog.BrewerModelStore
import com.spiderbiggen.tazza.presentation.catalog.CatalogFormViewModel
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.catalog.CatalogViewModel
import com.spiderbiggen.tazza.presentation.catalog.GrinderModelStore
import com.spiderbiggen.tazza.presentation.catalog.RoasterStore
import com.spiderbiggen.tazza.presentation.gear.BrewerStore
import com.spiderbiggen.tazza.presentation.gear.GearFormViewModel
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.gear.GearViewModel
import com.spiderbiggen.tazza.presentation.gear.GrindSettingsViewModel
import com.spiderbiggen.tazza.presentation.gear.GrinderStore
import com.spiderbiggen.tazza.presentation.home.HomeViewModel
import com.spiderbiggen.tazza.presentation.imports.ShopImportViewModel
import com.spiderbiggen.tazza.presentation.login.LoginViewModel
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
import com.spiderbiggen.tazza.presentation.recipes.MethodFormViewModel
import com.spiderbiggen.tazza.presentation.recipes.RecipeFormViewModel
import com.spiderbiggen.tazza.presentation.recipes.RecipeListViewModel
import com.spiderbiggen.tazza.presentation.timer.TimerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin module with the use cases and view models of the screens. The entry point must also load a
 * module that binds the `:domain` repository interfaces and the Coil components that load a photo,
 * and one with the [DeviceName].
 */
val presentationModule = module {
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
    factory { GetHomeFromRepositories.Brewing(get(), get(), get(), get()) }
    factory<GetHome> { GetHomeFromRepositories(get(), get(), get(), get()) }
    factory<GetRecipeBook> { GetRecipeBookFromRepositories(get(), get(), get(), get()) }
    factory<SaveBean> { SaveBeanToRepositories(get(), get()) }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { CatalogViewModel(get(), get(), get(), get(), get()) }
    factory { BeanStore(get(), get(), get(), get()) }
    viewModel { (key: BeanFormKey) ->
        BeanFormViewModel(key, get(), BeanChoices(get(), get(), get()), get(), get())
    }
    // Takes the bean's id as a plain string, the way the navigation key holds it.
    viewModel { (id: String) -> BeanDetailViewModel(BeanId(id), get(), get(), get(), get()) }
    viewModel { (key: LogBrewKey) ->
        val source =
            BrewSource(
                BeanId(key.beanId),
                key.bagId?.let(::BagId),
                key.plan,
                key.brewId?.let(::BrewId),
            )
        LogBrewViewModel(source, get(), get(), get(), get())
    }
    viewModel { (key: BrewDetailKey) ->
        BrewDetailViewModel(BeanId(key.beanId), BrewId(key.brewId), get())
    }
    viewModel { TimerViewModel(get()) }
    viewModel { BagListViewModel(get(), get()) }
    viewModel { (id: String) -> BagDetailViewModel(BagId(id), get(), get()) }
    viewModel { (key: BagFormKey) ->
        BagFormViewModel(BeanId(key.beanId), key.bagId?.let(::BagId), get(), get(), get(), get())
    }
    viewModel { GearViewModel(get(), get()) }
    viewModel { (key: GearFormKey) ->
        val store =
            when (key.kind) {
                GearKind.Grinder -> GrinderStore(get())
                GearKind.Brewer -> BrewerStore(get())
            }
        GearFormViewModel(key, store, get(), get(), get())
    }
    viewModel { (key: GrindSettingsKey) ->
        GrindSettingsViewModel(UserGrinderId(key.id), get(), get(), get(), get())
    }
    viewModel { RecipeListViewModel(get()) }
    viewModel { (key: MethodFormKey) -> MethodFormViewModel(key, get(), get(), get()) }
    viewModel { (key: RecipeFormKey) -> RecipeFormViewModel(key, get(), get(), get(), get()) }
    viewModel { (key: CatalogFormKey) ->
        val store =
            when (key.kind) {
                CatalogKind.Roaster -> RoasterStore(get(), get())
                CatalogKind.Grinder -> GrinderModelStore(get(), get())
                CatalogKind.Brewer -> BrewerModelStore(get(), get())
            }
        CatalogFormViewModel(key, store, get(), get(), get())
    }
    viewModel { ShopImportViewModel(get(), get(), get()) }
    viewModel { OfflineNoticeViewModel(get()) }
    viewModel { AccountViewModel(get(), get(), get()) }
    viewModel { AdminAccessViewModel(get()) }
    viewModel { LoginViewModel(get(), get(), get()) }
}
