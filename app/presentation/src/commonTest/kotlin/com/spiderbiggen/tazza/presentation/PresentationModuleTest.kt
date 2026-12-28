package com.spiderbiggen.tazza.presentation

import androidx.lifecycle.SavedStateHandle
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.presentation.beans.BeanDetailUiState
import com.spiderbiggen.tazza.presentation.beans.BeanDetailViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanFormViewModel
import com.spiderbiggen.tazza.presentation.brews.LogBrewUiState
import com.spiderbiggen.tazza.presentation.brews.LogBrewViewModel
import com.spiderbiggen.tazza.presentation.catalog.CatalogBean
import com.spiderbiggen.tazza.presentation.catalog.CatalogContent
import com.spiderbiggen.tazza.presentation.catalog.CatalogFormViewModel
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.catalog.CatalogViewModel
import com.spiderbiggen.tazza.presentation.gear.GearFormViewModel
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.home.HomeUiState
import com.spiderbiggen.tazza.presentation.home.HomeViewModel
import com.spiderbiggen.tazza.presentation.login.LoginViewModel
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.navigation.LogBrewKey
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication

@OptIn(ExperimentalCoroutinesApi::class)
class PresentationModuleTest {
    private val koin = koinApplication {
        modules(presentationModule, fakeRepositories(FakeBeanRepository()))
    }
        .koin

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given fake repositories when the list view model is resolved then it loads them`() =
        runTest {
            val viewModel = koin.get<CatalogViewModel> { parametersOf(SavedStateHandle()) }
            show(viewModel.state)
            advanceUntilIdle()

            val content = assertIs<CatalogContent.Loaded>(viewModel.state.value.content)
            val expected = listOf(CatalogBean(BeanWithRoaster(nameOnlyBean, null)))
            assertEquals(expected, content.matches.beans)
        }

    @Test
    fun `given fake repositories when the home view model is resolved then it loads them`() =
        runTest {
            val viewModel = koin.get<HomeViewModel> { parametersOf(SavedStateHandle()) }
            show(viewModel.state)
            advanceUntilIdle()

            val content = assertIs<HomeUiState.Content>(viewModel.state.value)
            assertEquals(1, content.home.gear.grinders.size)
        }

    @Test
    fun `given a bean id when the detail view model is resolved then it loads that bean`() =
        runTest {
            val viewModel = koin.get<BeanDetailViewModel> { parametersOf(nameOnlyBean.id) }
            show(viewModel.state)
            advanceUntilIdle()

            val expected = BeanDetail(nameOnlyBean, null, emptyList())
            assertEquals(BeanDetailUiState.Content(expected), viewModel.state.value)
        }

    @Test
    fun `given a bean id when the log form view model is resolved then it loads that bean`() =
        runTest {
            val viewModel =
                koin.get<LogBrewViewModel> {
                    parametersOf(LogBrewKey(nameOnlyBean.id), SavedStateHandle())
                }
            show(viewModel.state)
            advanceUntilIdle()

            val content = assertIs<LogBrewUiState.Content>(viewModel.state.value)
            assertEquals(nameOnlyBean.name, content.start.beanName)
        }

    @Test
    fun `given fake repositories when the bean form view model is resolved then it can save`() =
        runTest {
            val viewModel =
                koin.get<BeanFormViewModel> { parametersOf(BeanFormKey(), SavedStateHandle()) }
            show(viewModel.state)
            viewModel.texts.name.type("Gesha")
            viewModel.save()
            advanceUntilIdle()

            assertEquals('7', viewModel.state.value.savedBean?.value?.get(VERSION_INDEX))
        }

    @Test
    fun `given a kind when the gear form view model is resolved then it can save`() = runTest {
        GearKind.entries.forEach { kind ->
            val key = GearFormKey(kind, "new", isNew = true)
            val viewModel = koin.get<GearFormViewModel> { parametersOf(key, SavedStateHandle()) }
            show(viewModel.state)
            viewModel.edit { it.copy(modelId = aliasedModel.id.value) }
            viewModel.save()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isDone)
        }
    }

    @Test
    fun `given a kind when the catalog form view model is resolved then it loads`() = runTest {
        CatalogKind.entries.forEach { kind ->
            val key = CatalogFormKey(kind, "gone", isNew = false)
            val viewModel = koin.get<CatalogFormViewModel> { parametersOf(key, SavedStateHandle()) }
            show(viewModel.state)
            advanceUntilIdle()

            assertEquals(ErrorMessage.NotInCatalog, viewModel.state.value.loadError)
        }
    }

    @Test
    fun `given fake repositories when the login view model is resolved then it can log in`() =
        runTest {
            val viewModel = koin.get<LoginViewModel> { parametersOf(SavedStateHandle()) }
            show(viewModel.state)
            viewModel.username.type("barista")
            viewModel.password.type("pw")
            viewModel.submit()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isLoggedIn)
        }

    private companion object {
        const val VERSION_INDEX = 14
    }
}
