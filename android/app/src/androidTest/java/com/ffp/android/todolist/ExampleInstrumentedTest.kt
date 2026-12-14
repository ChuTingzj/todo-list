package com.ffp.android.todolist

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import com.ffp.android.todolist.data.FileTodoRepository
import com.ffp.android.todolist.data.TodoItem
import com.ffp.android.todolist.ui.theme.TodoListTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TodoInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun persistsEditsCompletionAndDeletionAcrossRepositoryInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = File(context.cacheDir, "todos-test-${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val repository = FileTodoRepository(directory)
            assertTrue(repository.load().isEmpty())
            repository.save(listOf(TodoItem("1", "Read"), TodoItem("2", "Read")))
            val restored = FileTodoRepository(directory).load()
            assertEquals(2, restored.size)
            repository.save(restored.filter { it.id == "2" }.map { it.copy(title = "Edited", completed = true) })
            assertEquals(listOf(TodoItem("2", "Edited", true)), FileTodoRepository(directory).load())
        } finally { directory.deleteRecursively() }
    }

    @Test fun blankInputIsDisabledAndSuccessfulAddClearsDraft() {
        var added = ""
        compose.setContent {
            TodoListTheme {
                TodoScreen(TodoUiState(busy = false), { title, saved -> added = title; saved() },
                    {}, {}, { _, _, _ -> }, {})
            }
        }
        compose.onNodeWithText("添加").assertIsNotEnabled()
        compose.onNodeWithText("待办事项").performTextInput("Read")
        compose.onNodeWithText("添加").performClick()
        compose.runOnIdle { assertEquals("Read", added) }
        compose.onNodeWithText("添加").assertIsNotEnabled()
    }

    @Test fun longListCanScrollToLastTask() {
        compose.setContent {
            TodoListTheme {
                TodoScreen(TodoUiState(items = List(100) { TodoItem("$it", "Task $it") }, busy = false),
                    { _, _ -> }, {}, {}, { _, _, _ -> }, {})
            }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(99)
        compose.onNodeWithText("Task 99").assertIsDisplayed()
    }
}
