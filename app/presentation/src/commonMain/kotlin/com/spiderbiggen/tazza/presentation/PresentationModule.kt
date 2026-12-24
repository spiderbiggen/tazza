package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.GetBeanBrews
import com.spiderbiggen.tazza.domain.usecases.GetBeanBrewsFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetailFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBeans
import com.spiderbiggen.tazza.domain.usecases.GetBeansFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetEspressoStart
import com.spiderbiggen.tazza.domain.usecases.GetEspressoStartFromRepositories
import com.spiderbiggen.tazza.domain.usecases.SaveBean
import com.spiderbiggen.tazza.domain.usecases.SaveBeanToRepositories
import com.spiderbiggen.tazza.presentation.beans.AddBeanViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanDetailViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanListViewModel
import com.spiderbiggen.tazza.presentation.brews.LogBrewViewModel
import com.spiderbiggen.tazza.presentation.gear.AddGrinderViewModel
import com.spiderbiggen.tazza.presentation.login.LoginViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin module with the use cases and view models of the screens. The entry point must also load a
 * module that binds the `:domain` repository interfaces, and one with the [DeviceName].
 */
val presentationModule = module {
    factory<GetBeans> { GetBeansFromRepositories(get(), get()) }
    factory<GetBeanDetail> { GetBeanDetailFromRepositories(get(), get(), get()) }
    factory<GetBeanBrews> { GetBeanBrewsFromRepositories(get(), get(), get()) }
    factory<GetEspressoStart> { GetEspressoStartFromRepositories(get(), get(), get(), get()) }
    factory<SaveBean> { SaveBeanToRepositories(get(), get()) }
    viewModel { BeanListViewModel(get(), get(), get()) }
    viewModel { AddBeanViewModel(get(), get(), get(), get(), get()) }
    // Takes the bean's id as a plain string, the way the navigation key holds it.
    viewModel { (id: String) -> BeanDetailViewModel(BeanId(id), get(), get(), get()) }
    viewModel { (beanId: String) -> LogBrewViewModel(BeanId(beanId), get(), get(), get(), get()) }
    viewModel { (id: String) ->
        AddGrinderViewModel(UserGrinderId(id), get(), get(), get())
    }
    viewModel { LoginViewModel(get(), get(), get()) }
}
