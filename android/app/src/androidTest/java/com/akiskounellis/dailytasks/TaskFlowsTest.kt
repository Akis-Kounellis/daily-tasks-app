package com.akiskounellis.dailytasks

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.akiskounellis.dailytasks.TestSupport.tasksFile
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** End-to-end flows on the emulator, through the real app, its storage and its system Back handling. */
@RunWith(AndroidJUnit4::class)
class TaskFlowsTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun setUp() = TestSupport.reset()

    @After fun tearDown() {
        scenario?.close()
        tasksFile.deleteRecursively()
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun createTask(title: String) {
        compose.onNodeWithContentDescription("Add task").performClick()
        compose.waitForText("New task")
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(title)
        compose.onNodeWithText("Create").performClick()
        compose.waitForNoText("New task")
        compose.waitForText(title)
    }

    @Test fun createAndEditTask() {
        launch()
        createTask("Book dentist")
        compose.onNodeWithText("Book dentist").performClick()
        compose.waitForDescription("Edit task")
        compose.onNodeWithContentDescription("Edit task").performClick()
        compose.waitForText("Edit task")
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Book dentist for Friday")
        compose.onNodeWithText("Save").performClick()
        compose.waitForText("Book dentist for Friday")
        compose.waitForText("Changes saved")
    }

    @Test fun completeAndUndo() {
        launch()
        createTask("Submit budget")
        compose.onNodeWithContentDescription("Complete task: Submit budget").performClick()
        compose.waitForDescription("Reopen task: Submit budget")
        compose.onNodeWithText("Undo").performClick()
        compose.waitForDescription("Complete task: Submit budget")
    }

    // UAT finding C: Task Details confirms the change in place (button label and a polite Status live region),
    // with no Undo snackbar, and closes a pending list Undo so it can't reverse the later change.
    @Test fun completeFromDetailsOffersNoUndo() {
        launch()
        createTask("Water plants")
        compose.onNodeWithContentDescription("Complete task: Water plants").performClick()
        compose.waitForText("Undo")
        compose.onNodeWithText("Water plants").performClick()
        compose.waitForDescription("Delete task")
        compose.onNodeWithText("Reopen task").performClick()
        compose.waitForText("Mark as complete")
        compose.waitForNoText("Undo")
        compose.onNodeWithText("Mark as complete").performClick()
        compose.waitForText("Reopen task")
        compose.waitForText("Completed today")
        Thread.sleep(1_500) // longer than a snackbar takes to appear
        compose.waitForIdle()
        compose.onAllNodesWithText("Undo").assertCountEquals(0)
        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite) and hasAnyDescendant(hasText("Completed today")),
            useUnmergedTree = true,
        ).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForDescription("Reopen task: Water plants")
    }

    @Test fun deleteFromDetailsAsksFirstThenOffersUndo() {
        launch()
        createTask("Renew registration")
        compose.onNodeWithText("Renew registration").performClick()
        compose.waitForDescription("Delete task")
        compose.onNodeWithContentDescription("Delete task").performClick()
        compose.waitForText("Delete task?")
        compose.onNodeWithText("“Renew registration” will be deleted.").assertExists() // UAT D-01
        compose.onNodeWithText("Delete").performClick()
        compose.waitForText("Task deleted")
        compose.waitForNoText("Renew registration")
        compose.onNodeWithText("Undo").performClick()
        compose.waitForText("Renew registration")
    }

    @Test fun unreadableFileShowsErrorAndTryAgainRecovers() {
        tasksFile.mkdirs() // a folder where the file should be: it can't be read (UAT D-12)
        launch()
        compose.waitForText("Couldn’t load your tasks")
        assertTrue("no add button while saved tasks can't be read", compose.hasNoDescription("Add task"))

        tasksFile.delete()
        tasksFile.writeText("""[{"id":"t1","title":"Call Mom","notes":"","due":null,"done":false,"completedAt":null,"createdAt":1790000000000}]""")
        compose.onNodeWithText("Try again").performClick()
        compose.waitForText("Call Mom")
        compose.waitForDescription("Add task")
        // The recovery is announced through the filter row's polite live region.
        compose.onNode(hasContentDescription("Filter tasks"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 task loaded"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test fun tasksAndChangesPersistAcrossLaunches() {
        launch()
        createTask("Order water filter")
        createTask("Prepare slides")
        compose.onNodeWithContentDescription("Complete task: Prepare slides").performClick()
        compose.waitUntil(8_000) {
            tasksFile.isFile && tasksFile.readText().let { it.contains("Order water filter") && it.contains("\"done\":true") }
        }
        scenario?.close()
        launch()
        compose.waitForText("Order water filter")
        compose.waitForDescription("Reopen task: Prepare slides")
        assertTrue(compose.onAllNodesWithText("Prepare slides").fetchSemanticsNodes().isNotEmpty())
    }
}
