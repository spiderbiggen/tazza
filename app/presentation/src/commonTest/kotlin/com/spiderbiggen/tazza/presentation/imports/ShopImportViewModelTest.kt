package com.spiderbiggen.tazza.presentation.imports

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ShopProduct
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeShopImportRepository
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleShop
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class ShopImportViewModelTest {
    private val imports = FakeShopImportRepository()
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()

    private fun viewModel() = ShopImportViewModel(imports, auth, savedState)

    /** Lets what was typed and requested take effect. */
    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
    }

    private fun TestScope.afterReading(address: String = " kiln.example "): ShopImportViewModel {
        val viewModel = viewModel()
        settle()
        viewModel.address.setTextAndPlaceCursorAtEnd(address)
        settle()
        viewModel.read()
        settle()
        // The name of the roaster was filled in.
        settle()
        return viewModel
    }

    private val chosenBeans = sampleShop.products.filter { it.isCoffee && !it.isInCatalog }
    private val coffees = chosenBeans.map { it.bean.id }.toSet()

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given an address when read then the coffees are shown and nothing is chosen`() = runTest {
        val empty = viewModel()
        settle()
        assertFalse(empty.state.value.canRead)

        val viewModel = afterReading()

        assertEquals(listOf("kiln.example"), imports.addresses)
        val state = viewModel.state.value
        assertEquals(sampleShop.products.filter { it.isCoffee }, state.products)
        assertEquals(1, state.otherCount)
        assertEquals("Kiln & Co", viewModel.roasterName.text.toString())
        assertEquals(emptySet(), state.chosen)
        assertFalse(state.canAdd || state.isReading)
    }

    @Test
    fun `given a shop that cannot be read when read then the message says why`() = runTest {
        mapOf(
                DomainError.Invalid("HTTP 422") to ErrorMessage.NotAShop,
                DomainError.Unavailable() to ErrorMessage.ShopUnavailable,
                DomainError.Unavailable(IllegalStateException()) to ErrorMessage.Unavailable,
                DomainError.Unauthorized to ErrorMessage.LoginExpired,
            )
            .forEach { (error, message) ->
                imports.shop = error.left()
                val state = afterReading().state.value
                assertEquals(message, state.readError)
                assertTrue(state.canRead)
            }
    }

    @Test
    fun `given a shop when another cannot be read then the first stays`() = runTest {
        val viewModel = afterReading()
        viewModel.toggleAll()
        imports.shop = DomainError.Unavailable().left()
        viewModel.read()
        settle()

        assertEquals(sampleShop, viewModel.state.value.shop)
        assertEquals(coffees, viewModel.state.value.chosen)
    }

    @Test
    fun `given products when chosen then those in the catalog cannot be`() = runTest {
        val viewModel = afterReading()

        sampleShop.products.forEach { viewModel.toggle(it.bean.id) }
        assertEquals(coffees, viewModel.state.value.chosen)
        viewModel.toggleAll()
        assertEquals(emptySet(), viewModel.state.value.chosen)
        viewModel.toggleAll()
        viewModel.toggle(completeBean.id)
        assertEquals(coffees - completeBean.id, viewModel.state.value.chosen)
    }

    @Test
    fun `given another product when it is hidden again then it is not chosen`() = runTest {
        val viewModel = afterReading()

        viewModel.toggleOther()
        assertEquals(sampleShop.products.size, viewModel.state.value.products.size)
        viewModel.toggle(nameOnlyBean.id)
        assertEquals(setOf(nameOnlyBean.id), viewModel.state.value.chosen)
        viewModel.toggleOther()

        assertEquals(emptySet(), viewModel.state.value.chosen)
    }

    @Test
    fun `given a large shop when beans are chosen then there is a limit`() = runTest {
        val products =
            List(MAX_CHOSEN + 1) {
                val bean = completeBean.copy(id = BeanId("$it"))
                ShopProduct(bean, isCoffee = true, isInCatalog = false)
            }
        imports.shop = sampleShop.copy(products = products).right()
        val viewModel = afterReading()

        assertEquals(emptySet(), viewModel.state.value.all)
        products.forEach { viewModel.toggle(it.bean.id) }
        assertEquals(MAX_CHOSEN, viewModel.state.value.chosen.size)
        viewModel.toggle(BeanId("0"))
        viewModel.toggle(products.last().bean.id)

        assertTrue(products.last().bean.id in viewModel.state.value.chosen)
    }

    @Test
    fun `given a failure when added again then the same beans are sent`() = runTest {
        val viewModel = afterReading()
        viewModel.toggleAll()
        viewModel.roasterName.setTextAndPlaceCursorAtEnd("Kiln ")
        settle()
        mapOf(
                DomainError.Unavailable() to ErrorMessage.Unavailable,
                DomainError.NotFound to ErrorMessage.ShopReadAgain,
            )
            .forEach { (error, message) ->
                imports.addResult = error.left()
                viewModel.add()
                settle()
                assertEquals(message, viewModel.state.value.addError)
                assertFalse(viewModel.state.value.isDone)
            }

        imports.addResult = Unit.right()
        viewModel.add()
        settle()

        assertTrue(viewModel.state.value.isDone)
        assertEquals(List(3) { "Kiln" to coffees }, imports.attempts)
    }

    @Test
    fun `given no name for the roaster when beans are chosen then they cannot be added`() =
        runTest {
            val viewModel = afterReading()
            viewModel.toggleAll()
            assertTrue(viewModel.state.value.canAdd)

            viewModel.roasterName.setTextAndPlaceCursorAtEnd(" ")
            settle()
            viewModel.add()
            settle()

            assertEquals(0, imports.attempts.size)
        }

    @Test
    fun `given an expired login when the user logs in then the choice is still there`() = runTest {
        val viewModel = afterReading()
        viewModel.toggleAll()
        imports.addResult = DomainError.Unauthorized.left()
        viewModel.add()
        settle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.state.value.addError)

        auth.login("barista", "pw", "Test device")
        settle()

        assertNull(viewModel.state.value.addError)
        assertEquals(coffees, viewModel.state.value.chosen)
    }

    @Test
    fun `given a typed address when the process ends then it is still there`() = runTest {
        afterReading()

        val restored = viewModel()
        settle()

        assertEquals(" kiln.example ", restored.address.text.toString())
        assertTrue(restored.state.value.canRead)
    }
}
