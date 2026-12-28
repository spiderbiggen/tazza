package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeRecipeRepository
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.navigation.RecipeFormKey
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleBook
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeFormViewModelTest {
    private val now = Instant.parse("2026-12-24T08:00:00Z")
    private val own = sampleBook.recipes.first().copy(isPublic = true)
    private val builtIn = sampleBook.recipes.last().copy(isPublic = true)
    private val recipes = FakeRecipeRepository(listOf(own, builtIn))
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()
    private val source = FakeSource(sampleBook.copy(recipes = recipes.recipes).right(), sampleBook)
    private var book by source::answer

    private val ownKey = RecipeFormKey(own.id, isNew = false)

    private fun TestScope.loaded(key: RecipeFormKey) =
        RecipeFormViewModel(
                key,
                { source.stored },
                source,
                recipes,
                auth,
                savedState,
                MapRecipeFormUiState(),
            ) {
                now
            }
            .also {
                show(it.state)
                advanceUntilIdle()
            }

    private val RecipeFormViewModel.content
        get() = assertIs<RecipeFormUiState.Content>(state.value)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a built-in recipe when copied then the copy is private and the other stays`() =
        runTest {
            val viewModel =
                loaded(RecipeFormKey(RecipeId("copy"), isNew = true, copyOf = builtIn.id))
            viewModel.content.form[RecipeField.Dose].show("16")
            viewModel.save()
            viewModel.save()
            advanceUntilIdle()

            assertEquals(SendStatus.Done, viewModel.content.status)
            val copy = recipes.recipes.last()
            assertEquals("copy" to 16.0, copy.id.value to copy.doseG)
            assertFalse(copy.isPublic || copy.isBuiltIn)
            assertEquals(builtIn.steps, copy.steps)
            assertEquals(listOf(own, builtIn, copy), recipes.recipes)
        }

    @Test
    fun `given an own recipe when corrected and deleted then it is stored and gone`() = runTest {
        val viewModel = loaded(ownKey)
        viewModel.content.form[RecipeField.Name].show("Better")
        viewModel.save()
        advanceUntilIdle()
        assertEquals(own.copy(name = "Better", updatedAt = now), recipes.recipes.last())

        val again = loaded(ownKey)
        again.delete()
        advanceUntilIdle()

        assertEquals(SendStatus.Done, again.content.status)
        assertEquals(listOf(builtIn), recipes.recipes)
    }

    @Test
    fun `given a new recipe when started then it has the method and nothing is deleted`() =
        runTest {
            val viewModel =
                loaded(RecipeFormKey(RecipeId("new"), true, methodId = pourOverMethod.id))
            assertEquals(pourOverMethod, viewModel.content.form.input.method(sampleBook))

            viewModel.save()
            viewModel.delete()
            advanceUntilIdle()

            assertEquals(SendStatus.Idle, viewModel.content.status)
            assertEquals(2, recipes.recipes.size)
        }

    @Test
    fun `given another method when chosen then a brewer that does not go with it is left out`() =
        runTest {
            val form = loaded(ownKey).content.form
            assertFalse(form.input.hasTemperature(sampleBook))

            form.chooseMethod(pourOverMethod)

            assertNull(form.input.brewerId)
            assertEquals(own.beanId, form.input.beanId)
        }

    @Test
    fun `given typed values when the app is ended then they are still there`() = runTest {
        val form = loaded(ownKey).content.form
        form.addStep()
        form.steps.single().note.show("Slowly")
        form.chooseBean(null)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        val restored = loaded(ownKey).content.form.input

        assertEquals(form.input, restored)
        assertEquals("0" to "Slowly", restored.steps.single().let { it.at to it.note })
    }

    @Test
    fun `given a recipe that is gone when opened then it says so`() = runTest {
        val gone = RecipeFormUiState.Error(ErrorMessage.RecipeNotFound)

        assertEquals(gone, loaded(RecipeFormKey(RecipeId("gone"), isNew = false)).state.value)
        assertEquals(
            gone,
            loaded(RecipeFormKey(RecipeId("a"), true, copyOf = RecipeId("gone"))).state.value,
        )
    }

    @Test
    fun `given an expired login when the user logs in then they can go on`() = runTest {
        val loadedBook = book
        book = DomainError.Unauthorized.left()
        val viewModel = loaded(ownKey)
        assertEquals(RecipeFormUiState.Error(ErrorMessage.LoginExpired), viewModel.state.value)

        book = loadedBook
        auth.login("barista", "secret", "phone")
        advanceUntilIdle()
        recipes.changeResult = DomainError.Unauthorized.left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(SendStatus.Failed(ErrorMessage.LoginExpired), viewModel.content.status)

        auth.login("barista", "secret", "phone")
        advanceUntilIdle()
        assertEquals(SendStatus.Idle, viewModel.content.status)
    }

    private fun bookWith(name: String) =
        sampleBook.copy(recipes = listOf(own.copy(name = name), builtIn))

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            val viewModel = loaded(ownKey)
            source.store(bookWith("Newer"))
            advanceUntilIdle()
            assertEquals("Newer", viewModel.content.form.input[RecipeField.Name])

            viewModel.content.form[RecipeField.Dose].show("19")
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            val added = pourOverMethod.copy(id = MethodId("added"))
            source.store(bookWith("Newest").let { it.copy(methods = it.methods + added) })
            advanceUntilIdle()

            val form = viewModel.content.form
            assertEquals(
                "Newer" to "19",
                form.input.let { it[RecipeField.Name] to it[RecipeField.Dose] },
            )
            assertEquals(added, form.book.methods.last())
        }

    @Test
    fun `given an untouched form when the app was ended then it takes over newer values`() =
        runTest {
            loaded(ownKey)
            book = bookWith("Newer").right()

            assertEquals("Newer", loaded(ownKey).content.form.input[RecipeField.Name])
        }
}
