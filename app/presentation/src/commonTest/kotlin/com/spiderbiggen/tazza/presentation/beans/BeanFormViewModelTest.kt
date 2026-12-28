package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.usecases.ObserveBeanDetailInRepositories
import com.spiderbiggen.tazza.domain.usecases.SaveBeanToRepositories
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBeanRepository
import com.spiderbiggen.tazza.presentation.FakeFlavorTagRepository
import com.spiderbiggen.tazza.presentation.FakeImageRepository
import com.spiderbiggen.tazza.presentation.FakeOriginRepository
import com.spiderbiggen.tazza.presentation.FakeRefresher
import com.spiderbiggen.tazza.presentation.FakeRoasterRepository
import com.spiderbiggen.tazza.presentation.clear
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.kilnRoaster
import com.spiderbiggen.tazza.presentation.preview.sampleFlavorTags
import com.spiderbiggen.tazza.presentation.preview.sampleOrigins
import com.spiderbiggen.tazza.presentation.preview.sampleRoasters
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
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
class BeanFormViewModelTest {
    private val beans = FakeBeanRepository(emptyList())
    private val roasters = FakeRoasterRepository(sampleRoasters.right())
    private val tags = FakeFlavorTagRepository(sampleFlavorTags.right())
    private val origins = FakeOriginRepository()
    private val refresher = FakeRefresher(beans, roasters, tags, origins)
    private val auth = FakeAuthRepository()
    private val images = FakeImageRepository()
    private val savedState = SavedStateHandle()
    private var idsMade = 0
    private val newRoaster = RoasterChoice("Fornace", id = null)

    private val stored =
        completeDetail.bean.copy(
            roasterId = kilnRoaster.id,
            barcode = "8711234567890",
            flavorTags = listOf(sampleFlavorTags.first().id),
        )

    private fun TestScope.viewModel(id: BeanId? = null, barcode: String? = null) =
        BeanFormViewModel(
                BeanFormKey(id, barcode),
                BeanStore(
                    ObserveBeanDetailInRepositories(beans, roasters, tags),
                    refresher,
                    SaveBeanToRepositories(beans, roasters),
                    beans,
                    images,
                ),
                BeanChoices(roasters, tags, origins, refresher),
                auth,
                savedState,
                MapBeanFormUiState(),
            ) {
                idsMade++
                NewBeanIds(id ?: BeanId("bean-$idsMade"), RoasterId("roaster-$idsMade"))
            }
            .also { show(it.state) }

    private fun TestScope.named() =
        viewModel().also {
            it.texts.name.type("Gesha")
            advanceUntilIdle()
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a new form when created then its choices load and it is empty`() = runTest {
        val viewModel = viewModel()
        assertEquals(BeanFormUiState(), viewModel.state.value)

        advanceUntilIdle()

        val expected =
            BeanFormUiState(
                roasters = Choices.Loaded(sampleRoasters),
                flavorTags = Choices.Loaded(sampleFlavorTags),
                origins = sampleOrigins,
            )
        assertEquals(expected, viewModel.state.value)
    }

    @Test
    fun `given origins that cannot be loaded when an origin is typed then it is saved`() = runTest {
        origins.origins = DomainError.Unavailable().left()
        val viewModel = named()
        viewModel.texts.origin.type("Yemen")
        advanceUntilIdle()

        assertEquals(0, viewModel.state.value.origins.size)
        viewModel.save()
        advanceUntilIdle()

        assertEquals("Yemen", beans.attempts.single().originCountry)
    }

    @Test
    fun `given a blank name when saved then nothing is sent`() = runTest {
        val viewModel = viewModel()
        viewModel.texts.name.type("  ")

        viewModel.save()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.canSave)
        assertEquals(emptyList(), beans.attempts)
    }

    @Test
    fun `given a name typed right before saving when saved twice then it is sent once`() = runTest {
        val viewModel = viewModel()

        viewModel.texts.name.type("Gesha")
        beans.latency = 1.seconds
        viewModel.save()
        assertTrue(shown(viewModel.state).isSending)
        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()

        assertEquals("Gesha", beans.attempts.single().name)
        assertEquals(BeanId("bean-1"), viewModel.state.value.savedBean)
        assertFalse(viewModel.state.value.isSending)
        assertEquals(emptyList(), roasters.attempts)
    }

    @Test
    fun `given roaster text without a choice when saved then nothing is sent`() = runTest {
        val viewModel = named()
        viewModel.texts.roaster.type("Kiln")

        viewModel.save()
        advanceUntilIdle()

        assertEquals(emptyList(), beans.attempts)
        assertEquals(emptyList(), roasters.attempts)
    }

    @Test
    fun `given a new roaster when chosen then it is stored only on saving`() = runTest {
        val viewModel = named()

        viewModel.edit { it.withRoaster(newRoaster) }
        advanceUntilIdle()
        assertEquals("Fornace", viewModel.texts.roaster.text.toString())
        assertEquals(emptyList(), roasters.attempts)
        viewModel.save()
        advanceUntilIdle()

        assertEquals("Fornace", roasters.attempts.single().name)
        assertEquals(roasters.attempts.single().id, beans.attempts.single().roasterId)
    }

    @Test
    fun `given the bean failed after its roaster when tried again then the ids are the same`() =
        runTest {
            val viewModel = named()
            viewModel.edit { it.withRoaster(newRoaster) }
            beans.saveResult = DomainError.Unavailable().left()
            viewModel.save()
            advanceUntilIdle()
            assertEquals(ErrorMessage.Unavailable, viewModel.state.value.sendError)
            assertEquals("Gesha", viewModel.state.value.form.name)

            beans.saveResult = Unit.right()
            viewModel.edit { it.copy(origin = "Panama") }
            viewModel.save()
            advanceUntilIdle()

            assertEquals(1, roasters.attempts.toSet().size)
            val (first, second) = beans.attempts
            assertEquals(first.copy(originCountry = "Panama"), second)
            assertEquals(1, idsMade)
            assertEquals(null, viewModel.state.value.sendError)
        }

    @Test
    fun `given choices that fail when retried then they load and the values are kept`() = runTest {
        roasters.roasters = DomainError.Unavailable().left()
        tags.tags = DomainError.Unavailable().left()
        val viewModel = named()
        val failed = Choices.Failed(ErrorMessage.Unavailable)
        assertEquals(failed, viewModel.state.value.roasters)
        assertEquals(failed, viewModel.state.value.flavorTags)
        assertTrue(viewModel.state.value.canSave)

        roasters.roasters = sampleRoasters.right()
        tags.tags = sampleFlavorTags.right()
        viewModel.loadRoasters()
        viewModel.loadFlavorTags()
        advanceUntilIdle()

        assertEquals(Choices.Loaded(sampleRoasters), viewModel.state.value.roasters)
        assertEquals(Choices.Loaded(sampleFlavorTags), viewModel.state.value.flavorTags)
        assertEquals("Gesha", viewModel.state.value.form.name)
    }

    @Test
    fun `given a rejected token when saving then values and error stay until a login`() = runTest {
        val viewModel = named()
        beans.saveResult = DomainError.Unauthorized.left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.state.value.sendError)

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.sendError)
        assertEquals("Gesha", viewModel.state.value.form.name)
    }

    @Test
    fun `given the app was ended after a failed save when restored then it is stored once`() =
        runTest {
            beans.saveResult = DomainError.Unavailable().left()
            val ended = named()
            ended.edit { it.withRoaster(newRoaster).copy(isBlend = true) }
            ended.save()
            advanceUntilIdle()

            val restored = viewModel()
            advanceUntilIdle()
            assertEquals(ended.state.value.form, restored.state.value.form)
            assertEquals("Gesha", restored.texts.name.text.toString())
            restored.save()
            advanceUntilIdle()

            assertEquals(2, beans.attempts.size)
            assertEquals(1, beans.attempts.toSet().size)
            assertEquals(1, roasters.attempts.toSet().size)
        }

    @Test
    fun `given a running save when typed then the field shows what was sent`() = runTest {
        val viewModel = named()

        viewModel.save()
        viewModel.texts.name.type("Other")
        advanceUntilIdle()

        assertEquals("Gesha", viewModel.texts.name.text.toString())
        assertEquals("Gesha", beans.attempts.single().name)
    }

    private suspend fun TestScope.existing(): BeanFormViewModel {
        beans.saveBean(stored)
        beans.attempts.clear()
        return viewModel(stored.id).also { advanceUntilIdle() }
    }

    @Test
    fun `given an existing bean when saved unchanged then nothing is lost`() = runTest {
        val plain = stored.copy(roastLevel = null, otherRoastLevel = "omni", roasterId = null)
        listOf(stored, plain).forEach { bean ->
            savedState.clear()
            beans.saveBean(bean)
            val viewModel = viewModel(bean.id)
            assertFalse(viewModel.state.value.hasForm)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.canSave)
            viewModel.save()
            advanceUntilIdle()

            assertEquals(bean, beans.attempts.last())
            assertEquals(bean.id, viewModel.state.value.savedBean)
        }
        assertEquals(emptyList(), roasters.attempts)
    }

    @Test
    fun `given an existing bean when it gets a new roaster then both are stored`() = runTest {
        val viewModel = existing()

        viewModel.edit { it.withRoaster(newRoaster).copy(process = "Honey") }
        viewModel.save()
        advanceUntilIdle()

        val roaster = roasters.attempts.single()
        assertEquals("Fornace", roaster.name)
        val expected = stored.copy(roasterId = roaster.id, process = "Honey")
        assertEquals(expected, beans.attempts.single())
    }

    @Test
    fun `given a roaster that does not load when opened then the form waits for a retry`() =
        runTest {
            roasters.roasters = DomainError.Unavailable().left()
            val viewModel = existing()
            assertEquals(ErrorMessage.Unavailable, viewModel.state.value.loadError)
            assertFalse(viewModel.state.value.hasForm)
            viewModel.save()
            viewModel.delete()
            advanceUntilIdle()
            assertEquals(emptyList(), beans.attempts)

            roasters.roasters = sampleRoasters.right()
            viewModel.load()
            advanceUntilIdle()

            assertEquals(null, viewModel.state.value.loadError)
            assertEquals(kilnRoaster.name, viewModel.texts.roaster.text.toString())
        }

    @Test
    fun `given a bean that is gone when opened then it says so`() = runTest {
        val viewModel = viewModel(BeanId("gone"))
        advanceUntilIdle()

        assertEquals(ErrorMessage.BeanNotFound, viewModel.state.value.loadError)
    }

    @Test
    fun `given each refusal when saved or deleted then its reason is shown`() = runTest {
        val viewModel = existing()
        val expected =
            mapOf(
                DomainError.Forbidden to ErrorMessage.UsedByOthers,
                DomainError.InUse to ErrorMessage.InUse,
                DomainError.NotFound to ErrorMessage.BeanNotFound,
            )
        expected.forEach { (error, message) ->
            beans.saveResult = error.left()
            listOf(viewModel::save, viewModel::delete).forEach { send ->
                send()
                advanceUntilIdle()
                assertEquals(message, viewModel.state.value.sendError)
                assertTrue(viewModel.state.value.canEdit)
            }
        }
    }

    @Test
    fun `given an existing bean when deleted then it is gone`() = runTest {
        val viewModel = existing()

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isDeleted)
        assertEquals(null, viewModel.state.value.savedBean)
        assertEquals(emptyList<Bean>().right(), beans.beans)
    }

    @Test
    fun `given a changed bean when the app was ended then the change is kept`() = runTest {
        existing().texts.process.type("Honey")
        advanceUntilIdle()

        val restored = viewModel(stored.id)
        advanceUntilIdle()

        assertEquals("Honey", restored.texts.process.text.toString())
        assertEquals("8711234567890", restored.texts.barcode.text.toString())
    }

    @Test
    fun `given a chosen photo when it is uploaded then the bean is stored with it`() = runTest {
        val viewModel = named()

        images.latency = 1.seconds
        viewModel.photos.upload { byteArrayOf(1) }
        assertEquals(PhotoStatus.Uploading, shown(viewModel.state).photo)
        assertFalse(viewModel.state.value.canSave)
        advanceUntilIdle()
        assertEquals(PhotoStatus.Idle, viewModel.state.value.photo)
        viewModel.save()
        advanceUntilIdle()

        assertEquals(ImageId("photo-1"), beans.attempts.single().photo)
        assertEquals(emptyList(), images.deleted)
    }

    @Test
    fun `given a failed upload when shown then the form can still be saved`() = runTest {
        val viewModel = named()
        val failures =
            mapOf(
                DomainError.Invalid("HTTP 415") to ErrorMessage.PhotoUnusable,
                DomainError.Unavailable() to ErrorMessage.Unavailable,
                DomainError.Unauthorized to ErrorMessage.LoginExpired,
            )
        viewModel.photos.upload { null }
        advanceUntilIdle()
        assertEquals(
            PhotoStatus.Failed(ErrorMessage.PhotoUnusable),
            viewModel.state.value.photo,
        )
        assertEquals(0, images.uploads.size)
        failures.forEach { (error, message) ->
            images.uploadError = error
            viewModel.photos.upload { byteArrayOf(1) }
            advanceUntilIdle()
            assertEquals(PhotoStatus.Failed(message), viewModel.state.value.photo)
        }
        assertTrue(viewModel.state.value.canSave)

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()
        assertEquals(PhotoStatus.Idle, viewModel.state.value.photo)
    }

    @Test
    fun `given a bean with a photo when only its name changes then it keeps the photo`() = runTest {
        val viewModel = existingWithPhoto()
        viewModel.texts.name.type("Gesha")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(ImageId("old"), beans.attempts.last().photo)
        assertEquals(emptyList(), images.deleted)
    }

    @Test
    fun `given a replaced photo when the bean is stored then the old ones are deleted`() = runTest {
        val viewModel = existingWithPhoto()
        // The server refuses when something else shows it, which is not a problem.
        images.deleteResult = DomainError.InUse.left()
        repeat(2) {
            viewModel.photos.upload { byteArrayOf(1) }
            advanceUntilIdle()
        }
        beans.saveResult = DomainError.Unavailable().left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(emptyList(), images.deleted)

        beans.saveResult = Unit.right()
        viewModel.save()
        advanceUntilIdle()

        assertEquals(ImageId("photo-2"), beans.attempts.last().photo)
        assertEquals(listOf("old", "photo-1"), images.deleted)
        assertEquals(stored.id, viewModel.state.value.savedBean)
    }

    @Test
    fun `given a bean with a photo when it is deleted then so is the photo`() = runTest {
        val viewModel = existingWithPhoto()

        viewModel.delete()
        advanceUntilIdle()

        assertEquals(listOf("old"), images.deleted)
    }

    private suspend fun TestScope.existingWithPhoto(): BeanFormViewModel {
        beans.saveBean(stored.copy(photo = ImageId("old")))
        return viewModel(stored.id).also { advanceUntilIdle() }
    }

    @Test
    fun `given a scanned bag when the bean is entered then it is stored with the barcode`() =
        runTest {
            val viewModel = viewModel(barcode = "871")
            viewModel.texts.name.type("Gesha")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isUnknownBarcode)
            viewModel.texts.barcode.type("872")
            advanceUntilIdle()

            val restored = viewModel(barcode = "871")
            restored.save()
            advanceUntilIdle()

            assertEquals("872", beans.attempts.single().barcode)
        }

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            val viewModel = existing()
            beans.rows.change { all -> all.map { it.copy(process = "Honey") } }
            advanceUntilIdle()
            assertEquals("Honey", viewModel.texts.process.text.toString())

            viewModel.texts.variety.type("Gesha")
            advanceUntilIdle()
            beans.rows.change { all -> all.map { it.copy(process = "Natural") } }
            advanceUntilIdle()
            assertEquals("Honey", viewModel.texts.process.text.toString())
            assertEquals("Gesha", viewModel.texts.variety.text.toString())
        }
}
