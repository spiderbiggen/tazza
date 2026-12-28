package com.spiderbiggen.tazza.presentation.catalog

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBrewerRepository
import com.spiderbiggen.tazza.presentation.FakeGear
import com.spiderbiggen.tazza.presentation.FakeImageRepository
import com.spiderbiggen.tazza.presentation.FakeModelRepository
import com.spiderbiggen.tazza.presentation.FakeRefresher
import com.spiderbiggen.tazza.presentation.FakeRoasterRepository
import com.spiderbiggen.tazza.presentation.clear
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.bambinoPlus
import com.spiderbiggen.tazza.presentation.preview.kiln
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogFormViewModelTest {
    private val roasters = FakeRoasterRepository(listOf(kiln).right())
    private val gear = FakeGear()
    private val brewers = FakeBrewerRepository()
    private val models = FakeModelRepository(gear, brewers)
    private val auth = FakeAuthRepository()
    private val images = FakeImageRepository()
    private val savedState = SavedStateHandle()
    private val refresher = FakeRefresher(roasters = roasters, gear = gear, brewers = brewers)

    private fun TestScope.viewModel(kind: CatalogKind, id: String? = null): CatalogFormViewModel {
        val store =
            when (kind) {
                CatalogKind.Roaster -> RoasterStore(roasters, images, refresher)
                CatalogKind.Grinder -> GrinderModelStore(gear, models, refresher)
                CatalogKind.Brewer -> BrewerModelStore(brewers, models, refresher)
            }
        val key = CatalogFormKey(kind, id ?: "new", isNew = id == null)
        return CatalogFormViewModel(key, store, auth, savedState, images, MapCatalogFormUiState())
            .also {
                show(it.state)
                advanceUntilIdle()
            }
    }

    private fun TestScope.type(
        form: CatalogFormViewModel,
        vararg texts: Pair<CatalogField, String>,
    ) {
        texts.forEach { (field, text) -> form.texts[field].type(text) }
        advanceUntilIdle()
    }

    private fun TestScope.save(form: CatalogFormViewModel) {
        form.save()
        advanceUntilIdle()
    }

    private val CatalogFormViewModel.now
        get() = state.value

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a new roaster when only its name is entered then it is stored`() = runTest {
        val form = viewModel(CatalogKind.Roaster)
        assertFalse(form.now.canSave)
        type(form, CatalogField.Name to "  ")
        assertFalse(form.now.canSave)

        type(form, CatalogField.Name to " Nordlys ")
        assertTrue(form.now.canSave)
        save(form)

        assertTrue(form.now.isDone)
        assertEquals(listOf(Roaster(RoasterId("new"), "Nordlys", null, null)), roasters.attempts)
    }

    @Test
    fun `given a new grinder when it is entered then the usual values are filled in`() = runTest {
        val form = viewModel(CatalogKind.Grinder)
        type(form, CatalogField.Brand to "Two", CatalogField.Name to "Clicks")
        assertFalse(form.now.canSave)
        type(form, CatalogField.MainMax to "40", CatalogField.Aliases to "2C, , Deux ")
        save(form)

        val expected =
            GrinderModel(
                GrinderModelId("new"),
                "Two",
                "Clicks",
                FinerIs.Lower,
                DialRange(0.0, 40.0, 1.0),
                fine = null,
                aliases = listOf("2C", "Deux"),
                scale = GrinderScale.Clicks,
            )
        assertEquals(expected, gear.models.getOrNull()?.last())
    }

    @Test
    fun `given two dials when chosen then the settings of both are needed`() = runTest {
        val form = viewModel(CatalogKind.Grinder)
        type(
            form,
            CatalogField.Brand to "Two",
            CatalogField.Name to "Dials",
            CatalogField.MainMax to "10",
        )
        assertTrue(form.now.canSave)
        form.edit { it.copy(scale = GrinderScale.CoarseFine, finerIs = FinerIs.Higher) }
        assertFalse(shown(form.state).canSave)
        type(form, CatalogField.FineMax to "9", CatalogField.FineStep to "0,5")
        save(form)

        val stored = gear.models.getOrNull()?.last()
        assertEquals(DialRange(0.0, 9.0, 0.5), stored?.fine)
        assertEquals(FinerIs.Higher, stored?.finerIs)
    }

    @Test
    fun `given a dial that is not a range when entered then it cannot be saved`() = runTest {
        val form = viewModel(CatalogKind.Grinder)
        type(
            form,
            CatalogField.Brand to "Two",
            CatalogField.Name to "Dials",
            CatalogField.MainMin to "20",
        )
        listOf("10", "20", "x", "").forEach {
            type(form, CatalogField.MainMax to it)
            assertFalse(form.now.canSave, it)
        }
        type(form, CatalogField.MainMax to "30")
        assertTrue(form.now.canSave)
        type(form, CatalogField.MainStep to "0")
        assertFalse(form.now.canSave)
    }

    @Test
    fun `given a new brewer when its type and temperature are chosen then it is stored`() =
        runTest {
            val form = viewModel(CatalogKind.Brewer)
            type(
                form,
                CatalogField.Brand to "Hario",
                CatalogField.Name to "V60",
                CatalogField.Notes to "Size 02",
            )
            assertFalse(form.now.canSave)
            form.edit { it.copy(category = MethodCategory.Filter) }
            assertFalse(form.now.canSave)
            form.edit { it.copy(tempControl = TempControl.Adjustable) }
            save(form)

            val expected =
                BrewerModel(
                    BrewerModelId("new"),
                    "Hario",
                    "V60",
                    MethodCategory.Filter,
                    TempControl.Adjustable,
                    notes = "Size 02",
                )
            assertEquals(expected, brewers.models.getOrNull()?.last())
        }

    @Test
    fun `given existing rows when saved unchanged then nothing is lost`() = runTest {
        val dials =
            aliasedModel.copy(
                aliases = listOf("One", "Two"),
                main = DialRange(0.5, 10.0, 0.125),
                fine = DialRange(1.0, 9.0, 0.25),
                scale = GrinderScale.CoarseFine,
                burrTag = "64 mm",
            )
        val full = bambinoPlus.copy(notes = "54 mm")
        val web = kiln.copy(website = "https://kiln.test")
        gear.models = listOf(dials).right()
        brewers.models = listOf(full).right()
        roasters.roasters = listOf(web).right()
        val rows =
            mapOf(
                CatalogKind.Grinder to dials.id.value,
                CatalogKind.Brewer to full.id.value,
                CatalogKind.Roaster to web.id.value,
            )

        rows.forEach { (kind, id) ->
            savedState.clear()
            val form = viewModel(kind, id)
            assertTrue(form.now.canSave, "$kind")
            save(form)
        }

        assertEquals(listOf(dials), gear.models.getOrNull())
        assertEquals(listOf(full), brewers.models.getOrNull())
        assertEquals(listOf(web), roasters.roasters.getOrNull())
    }

    @Test
    fun `given a row that is gone or a server that is down when opened then it says so`() =
        runTest {
            listOf(CatalogKind.Roaster, CatalogKind.Grinder, CatalogKind.Brewer).forEach {
                val form = viewModel(it, "gone")
                assertEquals(ErrorMessage.NotInCatalog, form.now.loadError)
                assertFalse(form.now.hasForm)
            }
            roasters.roasters = DomainError.Unavailable().left()
            val form = viewModel(CatalogKind.Roaster, kiln.id.value)
            assertEquals(ErrorMessage.Unavailable, form.now.loadError)

            roasters.roasters = listOf(kiln).right()
            refresher.gate = CompletableDeferred()
            form.load()
            assertNull(shown(form.state).loadError)
            refresher.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(kiln.name, form.texts[CatalogField.Name].text.toString())
        }

    @Test
    fun `given each refusal when saved then its reason is shown and the values are kept`() =
        runTest {
            val form = viewModel(CatalogKind.Roaster, kiln.id.value)
            type(form, CatalogField.Name to "Kiln")
            val expected =
                mapOf(
                    DomainError.Forbidden to ErrorMessage.UsedByOthers,
                    DomainError.InUse to ErrorMessage.InUse,
                    DomainError.NotFound to ErrorMessage.NotInCatalog,
                    DomainError.Unauthorized to ErrorMessage.LoginExpired,
                )
            expected.forEach { (error, message) ->
                roasters.saveResult = error.left()
                save(form)
                assertEquals(message, form.now.sendError)
            }
            assertEquals("Kiln", form.now.form[CatalogField.Name])

            auth.login("barista", "pw", "Pixel")
            advanceUntilIdle()
            assertNull(form.now.sendError)
        }

    @Test
    fun `given a failed save when the app was ended then trying again uses the same id`() =
        runTest {
            roasters.saveResult = DomainError.Unavailable().left()
            val form = viewModel(CatalogKind.Roaster)
            type(form, CatalogField.Name to "Nordlys", CatalogField.Country to "Denmark")
            save(form)

            roasters.saveResult = Unit.right()
            val restored = viewModel(CatalogKind.Roaster)
            assertTrue(restored.now.canSave)
            save(restored)

            assertEquals(1, roasters.attempts.toSet().size)
            assertEquals("Denmark", roasters.attempts.last().country)
        }

    @Test
    fun `given changed values of an existing row when the app was ended then they are kept`() =
        runTest {
            type(viewModel(CatalogKind.Roaster, kiln.id.value), CatalogField.Name to "Kiln")

            val restored = viewModel(CatalogKind.Roaster, kiln.id.value)

            assertEquals("Kiln", restored.texts[CatalogField.Name].text.toString())
        }

    @Test
    fun `given a running save when something is typed then it is undone`() = runTest {
        val form = viewModel(CatalogKind.Roaster)
        type(form, CatalogField.Name to "Nordlys")
        form.save()
        form.save()
        type(form, CatalogField.Name to "Other")

        assertEquals("Nordlys", form.texts[CatalogField.Name].text.toString())
        assertEquals(1, roasters.attempts.size)
    }

    @Test
    fun `given existing rows when deleted then they are gone`() = runTest {
        val rows =
            mapOf(
                CatalogKind.Grinder to aliasedModel.id.value,
                CatalogKind.Brewer to bambinoPlus.id.value,
                CatalogKind.Roaster to kiln.id.value,
            )
        rows.forEach { (kind, id) ->
            savedState.clear()
            val form = viewModel(kind, id)
            form.delete()
            advanceUntilIdle()
            assertTrue(form.now.isDone)
        }

        assertEquals(emptyList(), gear.models.getOrNull())
        assertEquals(emptyList(), brewers.models.getOrNull())
        assertEquals(emptyList(), roasters.roasters.getOrNull())
    }

    @Test
    fun `given a new row when deleted then nothing happens`() = runTest {
        val form = viewModel(CatalogKind.Roaster)

        form.delete()
        advanceUntilIdle()

        assertFalse(form.now.isDone)
    }

    @Test
    fun `given a roaster with a logo when it is replaced or removed then the old one is deleted`() =
        runTest {
            roasters.roasters = listOf(kiln.copy(logo = ImageId("old"))).right()
            val form = viewModel(CatalogKind.Roaster, kiln.id.value)
            images.latency = 1.seconds
            form.photos.upload { byteArrayOf(1) }
            assertFalse(shown(form.state).canSave)
            advanceUntilIdle()
            save(form)
            assertEquals(ImageId("photo-1"), roasters.attempts.last().logo)
            assertEquals(listOf("old"), images.deleted)

            savedState.clear()
            val again = viewModel(CatalogKind.Roaster, kiln.id.value)
            again.edit { it.copy(photo = it.photo.with(null)) }
            save(again)
            assertNull(roasters.attempts.last().logo)
            assertEquals(listOf("old", "photo-1"), images.deleted)
        }

    @Test
    fun `given a roaster with a logo when it is deleted then so is the logo`() = runTest {
        roasters.roasters = listOf(kiln.copy(logo = ImageId("old"))).right()
        val form = viewModel(CatalogKind.Roaster, kiln.id.value)

        form.delete()
        advanceUntilIdle()

        assertEquals(listOf("old"), images.deleted)
    }

    @Test
    fun `given an expired login when a logo is uploaded then a new login solves it`() = runTest {
        images.uploadError = DomainError.Unauthorized
        val form = viewModel(CatalogKind.Roaster)
        form.photos.upload { byteArrayOf(1) }
        advanceUntilIdle()
        assertEquals(PhotoStatus.Failed(ErrorMessage.LoginExpired), form.now.photo)

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()

        assertEquals(PhotoStatus.Idle, form.now.photo)
    }

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            val form = viewModel(CatalogKind.Roaster, kiln.id.value)
            roasters.rows.change { listOf(kiln.copy(country = "Norway")) }
            advanceUntilIdle()
            assertEquals("Norway", form.texts[CatalogField.Country].text.toString())

            type(form, CatalogField.Name to "Kiln")
            roasters.rows.change { listOf(kiln.copy(country = "Denmark")) }
            advanceUntilIdle()
            assertEquals("Norway", form.texts[CatalogField.Country].text.toString())
            assertEquals("Kiln", form.texts[CatalogField.Name].text.toString())
        }
}
