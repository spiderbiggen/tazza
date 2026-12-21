package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetailFromRepositories
import com.spiderbiggen.tazza.domain.usecases.GetBeans
import com.spiderbiggen.tazza.domain.usecases.GetBeansFromRepositories
import com.spiderbiggen.tazza.presentation.beans.BeanDetailViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanListViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin module with the use cases and view models of the screens. The entry point must also load a
 * module that binds the `:domain` repository interfaces.
 */
val presentationModule = module {
    factory<GetBeans> { GetBeansFromRepositories(get(), get()) }
    factory<GetBeanDetail> { GetBeanDetailFromRepositories(get(), get(), get()) }
    viewModel { BeanListViewModel(get()) }
    // Takes the bean's id as a plain string, the way the navigation key holds it.
    viewModel { (id: String) -> BeanDetailViewModel(BeanId(id), get()) }
}
