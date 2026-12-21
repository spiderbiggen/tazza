package com.spiderbiggen.tazza.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AppTest {
    private val beans =
        FakeBeanRepository(
            List(LAST + 1) {
                nameOnlyBean.copy(id = BeanId("$it"), name = "Bean $it", process = "Process $it")
            }
        )

    @BeforeTest
    fun setUp() {
        startKoin { modules(presentationModule, fakeRepositories(beans)) }
    }

    @AfterTest fun tearDown() = stopKoin()

    @Test
    fun `given a scrolled list when a bean is opened and closed then the list is as it was`() =
        runComposeUiTest {
            setContent { App() }
            onNode(hasScrollToIndexAction()).performScrollToIndex(LAST)

            onNodeWithText("Bean $LAST").performClick()
            onNodeWithText("Process $LAST").assertIsDisplayed()
            onNodeWithText("Beans").assertDoesNotExist()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Bean $LAST").assertIsDisplayed()
            onNodeWithText("Bean 0").assertDoesNotExist()
            assertEquals(1, beans.listLoads)
        }

    @Test
    fun `given two beans when opened in turn then each shows its own facts`() = runComposeUiTest {
        setContent { App() }

        onNodeWithText("Bean 0").performClick()
        onNodeWithText("Process 0").assertIsDisplayed()
        onNodeWithContentDescription("Go back").performClick()
        onNodeWithText("Bean 1").performClick()

        onNodeWithText("Process 1").assertIsDisplayed()
    }

    private companion object {
        const val LAST = 40
    }
}
