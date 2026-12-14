package com.ffp.android.todolist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ffp.android.todolist.data.TodoItem
import com.ffp.android.todolist.data.TodoRepository
import com.ffp.android.todolist.data.newTodo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TodoUiState(
    val items: List<TodoItem> = emptyList(),
    val busy: Boolean = true,
    val loadFailed: Boolean = false,
    val saveFailed: Boolean = false
)

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(TodoUiState())
    val state = mutableState.asStateFlow()

    init { load() }

    fun load() {
        mutableState.value = mutableState.value.copy(busy = true)
        viewModelScope.launch {
            try {
                val items = withContext(Dispatchers.IO) { repository.load() }
                mutableState.value = TodoUiState(items = items, busy = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, loadFailed = true)
            }
        }
    }

    fun add(title: String, onSaved: () -> Unit) {
        val item = newTodo(title) ?: return
        update({ it + item }, onSaved)
    }

    fun toggle(id: String) = update({ items ->
        items.map { if (it.id == id) it.copy(completed = !it.completed) else it }
    })

    fun delete(id: String) = update({ items -> items.filterNot { it.id == id } })

    fun rename(id: String, title: String, onSaved: () -> Unit) {
        val trimmed = title.trim().takeIf { it.isNotEmpty() } ?: return
        update({ items -> items.map { if (it.id == id) it.copy(title = trimmed) else it } }, onSaved)
    }

    private fun update(transform: (List<TodoItem>) -> List<TodoItem>, onSaved: () -> Unit = {}) {
        val current = mutableState.value
        if (current.busy || current.loadFailed) return
        val next = transform(current.items)
        mutableState.value = current.copy(busy = true, saveFailed = false)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.save(next) }
                mutableState.value = TodoUiState(items = next, busy = false)
                onSaved()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableState.value = current.copy(busy = false, saveFailed = true)
            }
        }
    }
}
