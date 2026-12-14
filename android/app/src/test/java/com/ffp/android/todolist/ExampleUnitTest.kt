package com.ffp.android.todolist

import com.ffp.android.todolist.data.newTodo
import org.junit.Assert.*
import org.junit.Test

class TodoValidationTest {
    @Test fun rejectsBlankTitles() {
        assertNull(newTodo(""))
        assertNull(newTodo("  \n\t"))
    }

    @Test fun trimsTitlesAndKeepsDuplicateTasksIndependent() {
        val first = requireNotNull(newTodo("  Read a book  "))
        val second = requireNotNull(newTodo("Read a book"))
        assertEquals("Read a book", first.title)
        assertFalse(first.completed)
        assertNotEquals(first.id, second.id)
    }
}
