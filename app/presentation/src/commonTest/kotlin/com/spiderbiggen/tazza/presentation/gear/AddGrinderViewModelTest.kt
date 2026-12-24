package com.spiderbiggen.tazza.presentation.gear

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeGear
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.sampleModels
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
class AddGrinderViewModelTest {
    private val gear = FakeGear(own = emptyList()).apply { models = sampleModels.right() }
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()
    private val id = UserGrinderId("new")

    private fun viewModel() = AddGrinderViewModel(id, gear, auth, savedState)

    private fun TestScope.chosen() =
        viewModel().also {
            it.edit { form -> form.copy(modelId = aliasedModel.id.value) }
            advanceUntilIdle()
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given no model when saved then nothing is sent`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(Choices.Loaded(sampleModels), viewModel.state.value.models)

        viewModel.save()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.canSave)
        assertEquals(emptyList(), gear.attempts)
    }

    @Test
    fun `given only a model when saved twice then it is sent once and nothing else is set`() =
        runTest {
            val viewModel = chosen()

            viewModel.save()
            viewModel.save()
            advanceUntilIdle()

            assertEquals(listOf(UserGrinder(id, aliasedModel.id, null, null)), gear.attempts)
            assertTrue(viewModel.state.value.isSaved)
        }

    @Test
    fun `given a nickname and notes when saved then they are sent trimmed`() = runTest {
        val viewModel = chosen()
        viewModel.texts.nickname.type(" Kitchen ")
        viewModel.texts.notes.type("Burr at 6")

        viewModel.save()
        advanceUntilIdle()

        val sent = gear.attempts.single()
        assertEquals("Kitchen" to "Burr at 6", sent.nickname to sent.notes)
    }

    @Test
    fun `given models that fail when retried then they load and the values are kept`() = runTest {
        gear.models = DomainError.Unavailable().left()
        val viewModel = viewModel()
        viewModel.texts.nickname.type("Kitchen")
        advanceUntilIdle()
        assertEquals(Choices.Failed(ErrorMessage.Unavailable), viewModel.state.value.models)

        gear.models = sampleModels.right()
        viewModel.loadModels()
        advanceUntilIdle()

        assertEquals(Choices.Loaded(sampleModels), viewModel.state.value.models)
        assertEquals("Kitchen", viewModel.state.value.form.nickname)
    }

    @Test
    fun `given a failed save when tried again then the id is the same`() = runTest {
        val viewModel = chosen()
        gear.saveResult = DomainError.Unavailable().left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.Unavailable, viewModel.state.value.saveError)

        gear.saveResult = Unit.right()
        viewModel.texts.nickname.type("Kitchen")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(id, id), gear.attempts.map { it.id })
        assertEquals("Kitchen", gear.own.single().nickname)
    }

    @Test
    fun `given a rejected token when saving then values and error stay until a login`() = runTest {
        val viewModel = chosen()
        gear.saveResult = DomainError.Unauthorized.left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.state.value.saveError)

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.saveError)
        assertEquals(aliasedModel.id.value, viewModel.state.value.form.modelId)
    }

    @Test
    fun `given the app was ended when restored then the values are kept`() = runTest {
        val ended = chosen()
        ended.texts.nickname.type("Kitchen")
        advanceUntilIdle()

        val restored = viewModel()

        assertEquals(ended.state.value.form, restored.state.value.form)
        assertEquals("Kitchen", restored.texts.nickname.text.toString())
    }
}
