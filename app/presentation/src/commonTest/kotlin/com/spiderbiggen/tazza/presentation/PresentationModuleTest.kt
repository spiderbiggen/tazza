package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.presentation.beans.BeanDetailUiState
import com.spiderbiggen.tazza.presentation.beans.BeanDetailViewModel
import com.spiderbiggen.tazza.presentation.beans.BeanListUiState
import com.spiderbiggen.tazza.presentation.beans.BeanListViewModel
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class PresentationModuleTest {
    private val koin = koinApplication { modules(presentationModule, fakeRepositories) }.koin

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given fake repositories when the list view model is resolved then it loads them`() =
        runTest {
            val viewModel = koin.get<BeanListViewModel>()
            advanceUntilIdle()

            val expected = persistentListOf(BeanWithRoaster(nameOnlyBean, null))
            assertEquals(BeanListUiState.Content(expected), viewModel.state.value)
        }

    @Test
    fun `given a bean id when the detail view model is resolved then it loads that bean`() =
        runTest {
            val viewModel = koin.get<BeanDetailViewModel> { parametersOf(nameOnlyBean.id.value) }
            advanceUntilIdle()

            val expected = BeanDetail(nameOnlyBean, null, emptyList())
            assertEquals(BeanDetailUiState.Content(expected), viewModel.state.value)
        }
}

private val fakeRepositories = module {
    single<BeanRepository> {
        object : BeanRepository {
            override suspend fun getBeans(filter: BeanFilter) = listOf(nameOnlyBean).right()

            override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
                if (id == nameOnlyBean.id) nameOnlyBean.right() else DomainError.NotFound.left()
        }
    }
    single<RoasterRepository> {
        object : RoasterRepository {
            override suspend fun getRoasters() = emptyList<Roaster>().right()

            override suspend fun getRoaster(id: RoasterId) = DomainError.NotFound.left()
        }
    }
    single<FlavorTagRepository> {
        object : FlavorTagRepository {
            override suspend fun getFlavorTags() = emptyList<FlavorTag>().right()
        }
    }
}
