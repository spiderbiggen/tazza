package com.spiderbiggen.tazza.presentation.photos

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class PhotoFieldTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(
        id: ImageId? = null,
        status: PhotoStatus = PhotoStatus.Idle,
        subject: PhotoSubject = PhotoSubject.Bag,
        hasCamera: Boolean = true,
    ) = setContent {
        val take = { calls += "take" }
        val picker = PhotoPicker({ calls += "choose" }, if (hasCamera) take else null)
        val actions = PhotoActions(picker, { calls += "remove" }, { calls += "login" })
        TazzaTheme { PhotoField(subject, id, status, enabled = true, actions) }
    }

    @Test
    fun `given a camera when a photo is added then the user picks where it comes from`() =
        runComposeUiTest {
            show()

            listOf("Take a photo", "Choose from gallery").forEach {
                onNodeWithText("Add a photo of the bag").performClick()
                onNodeWithText(it).performClick()
                waitForIdle()
                onNodeWithText(it).assertDoesNotExist()
            }

            assertEquals(listOf("take", "choose"), calls)
        }

    @Test
    fun `given no camera when a logo is added then it goes straight to choosing one`() =
        runComposeUiTest {
            show(subject = PhotoSubject.Logo, hasCamera = false)

            onNodeWithText("Add the roaster's logo").performClick()

            assertEquals(listOf("choose"), calls)
        }

    @Test
    fun `given a photo when shown then it can be replaced and removed`() = runComposeUiTest {
        show(ImageId("photo"), hasCamera = false)
        onNodeWithContentDescription("Photo of the bag").assertExists()

        onNodeWithText("Replace").assertIsEnabled().performClick()
        onNodeWithContentDescription("Remove photo").performClick()

        assertEquals(listOf("choose", "remove"), calls)
    }

    @Test
    fun `given an upload when shown then nothing can be chosen`() = runComposeUiTest {
        show(ImageId("photo"), PhotoStatus.Uploading)

        onNodeWithContentDescription("Uploading the photo").assertExists()
        onNodeWithText("Replace").assertIsNotEnabled()
        onNodeWithContentDescription("Remove photo").assertIsNotEnabled()
    }

    @Test
    fun `given an expired login when shown then it offers a new one`() = runComposeUiTest {
        show(status = PhotoStatus.Failed(ErrorMessage.LoginExpired))

        onNodeWithText("Your login is no longer valid").assertExists()
        onNodeWithText("Log in").performClick()

        assertEquals(listOf("login"), calls)
    }
}
