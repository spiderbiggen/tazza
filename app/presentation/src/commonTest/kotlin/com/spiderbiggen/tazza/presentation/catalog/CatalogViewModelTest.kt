package com.spiderbiggen.tazza.presentation.catalog

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.usecases.ObserveCatalog
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBagRepository
import com.spiderbiggen.tazza.presentation.FakeRefresher
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.preview.blendBean
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.kiln
import com.spiderbiggen.tazza.presentation.preview.sampleBeans
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private val small = Catalog(sampleBeans.take(1), roasters = listOf(kiln))
    private val full = small.copy(beans = sampleBeans)
    private val bags = FakeBagRepository()
    private val source =
        FakeSource<Catalog?>(
            full.right(),
            null,
            ObserveCatalog.parts,
            others = FakeRefresher(bags = bags),
        )
    private var result by source::answer
    private var gate by source::gate
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()

    private fun viewModel() =
        CatalogViewModel(
            { source.stored },
            bags,
            source,
            auth,
            savedState,
            MapCatalogUiState(),
        )

    private fun TestScope.shown() =
        viewModel().also {
            show(it.state)
            advanceUntilIdle()
        }

    private val CatalogViewModel.content
        get() = state.value.content

    private val CatalogViewModel.loaded
        get() = assertIs<CatalogContent.Loaded>(content)

    private val CatalogViewModel.names
        get() = loaded.matches.beans.map { it.item.bean.name }

    private val allNames = sampleBeans.map { it.bean.name }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a catalog when created then loading is followed by all of it`() = runTest {
        val held = CompletableDeferred<Unit>().also { gate = it }
        val viewModel = viewModel()
        show(viewModel.state)
        assertEquals(CatalogContent.Loading, shown(viewModel.state).content)

        held.complete(Unit)
        advanceUntilIdle()

        assertEquals(allNames, viewModel.names)
        assertEquals(listOf(kiln), viewModel.loaded.matches.roasters)
    }

    @Test
    fun `given each kind of error when loaded then the matching message is shown`() = runTest {
        val expected =
            mapOf(
                DomainError.Unavailable() to ErrorMessage.Unavailable,
                DomainError.Unexpected(IllegalStateException()) to ErrorMessage.Unknown,
            )
        expected.forEach { (error, message) ->
            result = error.left()
            assertEquals(CatalogContent.Failed(message), shown().content)
        }
    }

    @Test
    fun `given an error when retried then loading is followed by the catalog`() = runTest {
        result = DomainError.Unavailable().left()
        val viewModel = shown()

        result = full.right()
        val held = CompletableDeferred<Unit>().also { gate = it }
        viewModel.retry()
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(CatalogContent.Loading, viewModel.content)
        held.complete(Unit)
        advanceUntilIdle()

        assertEquals(allNames, viewModel.names)
        assertEquals(2, source.loads)
    }

    @Test
    fun `given a missing part when retried then what is shown stays until it is there`() = runTest {
        val part = full.copy(roasters = emptyList(), isIncomplete = true)
        source.stored.value = Stored(part, isComplete = false)
        result = DomainError.Unavailable().left()
        val viewModel = shown()
        assertTrue(viewModel.loaded.isIncomplete)

        result = full.right()
        val held = CompletableDeferred<Unit>().also { gate = it }
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(allNames, viewModel.names)
        held.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(kiln), viewModel.loaded.matches.roasters)
    }

    @Test
    fun `given a catalog when a bean is saved then it is updated without a loading state`() =
        runTest {
            result = small.right()
            val viewModel = shown()
            assertEquals(allNames.take(1), viewModel.names)

            source.store(full)
            advanceUntilIdle()

            assertEquals(allNames, viewModel.names)
            assertEquals(1, source.loads)
        }

    @Test
    fun `given a stored catalog when the server is slow or gone then it is shown`() = runTest {
        source.store(small)
        result = DomainError.Unavailable().left()
        val held = CompletableDeferred<Unit>().also { gate = it }
        val viewModel = shown()
        assertEquals(allNames.take(1), viewModel.names)

        held.complete(Unit)
        advanceUntilIdle()

        assertEquals(allNames.take(1), viewModel.names)
    }

    @Test
    fun `given only a part of the catalog when it is loading then that is not shown as all`() =
        runTest {
            source.stored.value = Stored(small.copy(isIncomplete = true), isComplete = false)
            val held = CompletableDeferred<Unit>().also { gate = it }
            val viewModel = shown()
            assertEquals(CatalogContent.Loading, viewModel.content)

            result = DomainError.Unavailable().left()
            held.complete(Unit)
            advanceUntilIdle()

            assertEquals(allNames.take(1), viewModel.names)
            assertTrue(viewModel.loaded.isIncomplete)
        }

    @Test
    fun `given a rejected login when shown then the catalog is there without bags`() = runTest {
        bags.bags = DomainError.Unauthorized.left()

        val viewModel = shown()

        assertEquals(allNames, viewModel.names)
        assertEquals(false, viewModel.loaded.hasBags)
    }

    @Test
    fun `given bags that are never known when shown then nothing is marked or filtered on them`() =
        runTest {
            val unknown =
                object : BagRepository by bags {
                    override fun bags(beanId: BeanId?) =
                        flowOf(Stored(emptyList<Bag>(), isComplete = false))
                }
            // The refresh of the bags succeeds, because there is nothing to ask for.
            val viewModel =
                CatalogViewModel(
                    { source.stored },
                    unknown,
                    source,
                    auth,
                    savedState,
                    MapCatalogUiState(),
                )
            show(viewModel.state)
            viewModel.select { it.copy(isInBags = true) }
            advanceUntilIdle()

            assertEquals(false, viewModel.loaded.hasBags)
            assertEquals(allNames, viewModel.names)
            assertTrue(viewModel.loaded.matches.beans.none { it.isInBags })
        }

    @Test
    fun `given a search and filter when the app was ended then they still apply`() = runTest {
        val viewModel = shown()
        viewModel.search.type("pink")
        advanceUntilIdle()
        viewModel.select { it.copy(type = CatalogType.Beans, process = "Washed") }
        advanceUntilIdle()
        assertEquals(listOf(completeBean.name), viewModel.names)

        val restored = shown()

        val expected = CatalogSelection("pink", CatalogType.Beans, process = "Washed")
        assertEquals(expected, restored.state.value.selection)
        assertEquals("pink", restored.search.text.toString())
        assertEquals(listOf(completeBean.name), restored.names)
    }

    @Test
    fun `given another selection with a search when applied then the field shows it`() = runTest {
        val viewModel = shown()

        viewModel.select { CatalogSelection(kiln.name, CatalogType.Beans) }
        advanceUntilIdle()

        assertEquals(kiln.name, viewModel.search.text.toString())
        assertEquals(listOf(completeBean.name), viewModel.names)
    }

    @Test
    fun `given open and finished bags when shown then only beans of open ones are marked`() =
        runTest {
            val finished = Bag(BagId("2"), blendBean.id, finishedOn = LocalDate(2026, 1, 1))
            bags.bags = listOf(Bag(BagId("1"), completeBean.id), finished).right()

            val viewModel = shown()

            assertTrue(viewModel.loaded.hasBags)
            val marked = viewModel.loaded.matches.beans.filter { it.isInBags }
            assertEquals(listOf(completeBean), marked.map { it.item.bean })
        }

    @Test
    fun `given a bag that was added when shown again then its bean is marked`() = runTest {
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        shown.cancel()
        advanceUntilIdle()

        bags.saveBag(Bag(BagId("1"), completeBean.id))
        show(viewModel.state)
        advanceUntilIdle()

        assertEquals(1, viewModel.loaded.matches.beans.count { it.isInBags })
    }

    @Test
    fun `given a login when shown then it is known who the user is`() = runTest {
        assertEquals(auth.user, shown().loaded.user)

        auth.isLoggedIn = false
        assertEquals(null, shown().loaded.user)
    }

    @Test
    fun `given no login or bags that fail when shown then bags are not known`() = runTest {
        bags.bags = DomainError.Unavailable().left()
        assertEquals(false, shown().loaded.hasBags)

        bags.bags = listOf(Bag(BagId("1"), completeBean.id)).right()
        auth.isLoggedIn = false
        assertEquals(false, shown().loaded.hasBags)
    }

    @Test
    fun `given barcodes when looked up then one, several or no beans are found`() = runTest {
        val codes = listOf("871", "0123", "123")
        val coded =
            sampleBeans.take(3).zip(codes) { item, code ->
                item.copy(bean = item.bean.copy(barcode = code))
            }
        result = small.copy(beans = coded).right()
        val viewModel = shown()

        assertEquals(FoundBarcode.OneBean(coded.first().bean.id), viewModel.find("0871"))
        assertEquals(FoundBarcode.Unknown, viewModel.find("87"))
        assertEquals(coded.map { it.bean.name }, viewModel.names)
        assertEquals(FoundBarcode.SeveralBeans, viewModel.find("0123"))
        advanceUntilIdle()

        assertEquals(coded.drop(1).map { it.bean.name }, viewModel.names)
        assertEquals("123", viewModel.search.text.toString())
    }
}
