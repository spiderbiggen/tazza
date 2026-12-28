package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.ObserveBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBagRepository
import com.spiderbiggen.tazza.presentation.FakeRefresher
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.finishedBag
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BagFormViewModelTest {
    private val bags = FakeBagRepository(listOf(finishedBag).right())
    private val source =
        FakeSource<BeanDetail?>(
            completeDetail.right(),
            null,
            ObserveBeanDetail.parts,
            others = FakeRefresher(bags = bags),
        )
    private var bean by source::answer
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()

    private fun TestScope.loaded(bagId: BagId? = null) =
        BagFormViewModel(
                completeDetail.bean.id,
                bagId,
                { source.stored },
                source,
                bags,
                auth,
                savedState,
                MapBagFormUiState(),
            ) {
                sampleToday
            }
            .also {
                show(it.state)
                advanceUntilIdle()
            }

    private val BagFormViewModel.content
        get() = assertIs<BagFormUiState.Content>(state.value)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a new bag when saved right away then only its bean is stored`() = runTest {
        val viewModel = loaded()

        viewModel.save()
        advanceUntilIdle()

        val saved = bags.saved.single()
        assertEquals(Bag(saved.id, completeDetail.bean.id), saved)
        assertTrue(viewModel.content.isDone)
        assertFalse(viewModel.content.canEdit)
    }

    @Test
    fun `given another size when it is typed then it counts once it is above zero`() = runTest {
        val viewModel = loaded()
        viewModel.edit { it.copy(roastedOn = sampleToday, isOtherSize = true) }
        advanceUntilIdle()
        assertFalse(viewModel.content.canSave)
        viewModel.texts.otherSize.type("0")
        advanceUntilIdle()
        assertFalse(viewModel.content.canSave)

        viewModel.texts.otherSize.type("227,5")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(sampleToday to 227.5, bags.saved.single().run { roastedOn to weightG })
    }

    @Test
    fun `given a stored bag when corrected then the other fields are kept`() = runTest {
        val viewModel = loaded(finishedBag.id)
        assertEquals(finishedBag.weightG, viewModel.content.form.size)

        viewModel.edit { it.copy(roastedOn = sampleToday, size = null) }
        viewModel.save()
        advanceUntilIdle()

        val expected = finishedBag.copy(roastedOn = sampleToday, weightG = null)
        assertEquals(listOf(expected), bags.saved)
    }

    @Test
    fun `given a purchase when entered then it is stored and can be cleared`() = runTest {
        val viewModel = loaded()
        viewModel.edit { it.copy(purchasedOn = sampleToday, openedOn = sampleToday) }
        viewModel.texts.notes.type(" Gift ")
        listOf("abc", "99999999999").forEach {
            viewModel.texts.price.type(it)
            advanceUntilIdle()
            assertFalse(viewModel.content.canSave)
        }
        viewModel.texts.price.type("14,5")
        viewModel.save()
        advanceUntilIdle()

        val saved = bags.saved.single()
        val expected =
            Bag(
                saved.id,
                completeDetail.bean.id,
                purchasedOn = sampleToday,
                priceCents = 1450,
                openedOn = sampleToday,
                notes = "Gift",
            )
        assertEquals(expected, saved)
    }

    @Test
    fun `given a stored price and notes when emptied then the bag has none`() = runTest {
        val viewModel = loaded(finishedBag.id)
        assertEquals("14.50", viewModel.texts.price.text.toString())

        viewModel.texts.price.type("")
        viewModel.texts.notes.type("")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(finishedBag.copy(priceCents = null, notes = null)), bags.saved)
    }

    @Test
    fun `given a stored bag with an unusual size when loaded then it is in the field`() = runTest {
        bags.bags = listOf(finishedBag.copy(weightG = 227.0)).right()

        val viewModel = loaded(finishedBag.id)

        assertTrue(viewModel.content.form.isOtherSize)
        assertEquals("227", viewModel.texts.otherSize.text.toString())
    }

    @Test
    fun `given a failed save when repeated then the bag has the same id`() = runTest {
        bags.changeResult = DomainError.Unavailable().left()
        val viewModel = loaded()
        viewModel.save()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.Unavailable, viewModel.content.saveError)

        bags.changeResult = Unit.right()
        viewModel.edit { it.copy(size = BAG_SIZES.first()) }
        viewModel.save()
        advanceUntilIdle()

        assertEquals(2, bags.saved.size)
        assertEquals(1, bags.saved.map { it.id }.toSet().size)
        assertEquals(250.0, bags.saved.last().weightG)
    }

    @Test
    fun `given a rejected token when logged in again then the message is gone`() = runTest {
        bags.changeResult = DomainError.Unauthorized.left()
        val viewModel = loaded()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.content.saveError)

        auth.login("barista", "pw", "device")
        advanceUntilIdle()

        assertEquals(null, viewModel.content.saveError)
    }

    @Test
    fun `given entered values when the app was ended then they and the id are restored`() =
        runTest {
            val before = loaded()
            before.edit { it.copy(roastedOn = sampleToday, isOtherSize = true) }
            before.texts.otherSize.type("227")
            before.texts.notes.type("Gift")
            advanceUntilIdle()

            val after = loaded()

            assertEquals(before.content.form, after.content.form)
            assertEquals("227", after.texts.otherSize.text.toString())
            assertEquals("Gift", after.texts.notes.text.toString())
        }

    @Test
    fun `given a missing bean or bag when loaded then each has its message`() = runTest {
        assertEquals(
            BagFormUiState.Error(ErrorMessage.BagNotFound),
            loaded(BagId("gone")).state.value,
        )

        bean = DomainError.NotFound.left()
        val viewModel = loaded()
        assertEquals(BagFormUiState.Error(ErrorMessage.BeanNotFound), viewModel.state.value)

        bean = completeDetail.right()
        viewModel.load()
        advanceUntilIdle()
        assertEquals(completeDetail, viewModel.content.bean)
    }

    @Test
    fun `given a stored bag when deleted then it is gone and nothing else can be done`() = runTest {
        val viewModel = loaded(finishedBag.id)

        viewModel.delete()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.content.isDeleted)
        assertEquals(listOf(finishedBag.id), bags.deleted)
        assertEquals(emptyList(), bags.saved)
    }

    @Test
    fun `given a stored bag when deleting fails then it says why and can be tried again`() =
        runTest {
            val viewModel = loaded(finishedBag.id)
            bags.changeResult = DomainError.NotFound.left()

            viewModel.delete()
            advanceUntilIdle()

            assertEquals(ErrorMessage.BagNotFound, viewModel.content.saveError)
            assertFalse(viewModel.content.isDone)
            assertTrue(viewModel.content.canEdit)
        }

    @Test
    fun `given a new bag when deleted then nothing is sent`() = runTest {
        val viewModel = loaded()

        viewModel.delete()
        advanceUntilIdle()

        assertEquals(emptyList(), bags.deleted)
        assertFalse(viewModel.content.isDone)
    }

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            val viewModel = loaded(finishedBag.id)
            bags.rows.change { listOf(finishedBag.copy(notes = "Newer")) }
            advanceUntilIdle()
            assertEquals("Newer", viewModel.texts.notes.text.toString())

            viewModel.texts.notes.type("Mine")
            advanceUntilIdle()
            bags.rows.change { listOf(finishedBag.copy(notes = "Newest", priceCents = 1)) }
            advanceUntilIdle()
            assertEquals("Mine", viewModel.texts.notes.text.toString())

            val restored = loaded(finishedBag.id)
            assertEquals("Mine", restored.texts.notes.text.toString())
        }

    @Test
    fun `given an untouched form when the app was ended then it takes over newer values`() =
        runTest {
            loaded(finishedBag.id)
            bags.bags = listOf(finishedBag.copy(notes = "Newer")).right()

            assertEquals("Newer", loaded(finishedBag.id).texts.notes.text.toString())
        }

    @Test
    fun `given a stored bag when the server is slow then it can be corrected`() = runTest {
        source.store(completeDetail)
        bags.rows.load()
        source.gate = CompletableDeferred()

        assertTrue(loaded(finishedBag.id).content.canEdit)
    }
}
