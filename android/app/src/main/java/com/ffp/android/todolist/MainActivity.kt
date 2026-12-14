package com.ffp.android.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ffp.android.todolist.data.FileTodoRepository
import com.ffp.android.todolist.data.TodoItem
import com.ffp.android.todolist.ui.theme.TodoListTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TodoViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TodoViewModel(FileTodoRepository(applicationContext.filesDir)) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TodoListTheme {
                val state by viewModel.state.collectAsState()
                TodoScreen(state, viewModel::add, viewModel::toggle, viewModel::delete,
                    viewModel::rename, viewModel::load)
            }
        }
    }
}

@Composable
fun TodoScreen(
    state: TodoUiState,
    onAdd: (String, () -> Unit) -> Unit,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRename: (String, String, () -> Unit) -> Unit,
    onRetry: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var editTitle by rememberSaveable { mutableStateOf("") }
    val enabled = !state.busy && !state.loadFailed
    val add = { if (enabled && draft.isNotBlank()) onAdd(draft) { draft = "" } }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = draft, onValueChange = { draft = it },
                    modifier = Modifier.weight(1f), enabled = enabled, singleLine = true,
                    label = { Text(stringResource(R.string.task_title)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }))
                Button(onClick = { add() }, enabled = enabled && draft.isNotBlank()) {
                    Text(stringResource(R.string.add))
                }
            }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.loadFailed) {
                Text(stringResource(R.string.load_failed), color = MaterialTheme.colorScheme.error)
                Button(onClick = onRetry, enabled = !state.busy) { Text(stringResource(R.string.retry)) }
            }
            if (state.saveFailed) Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
            if (state.items.isEmpty() && !state.busy && !state.loadFailed) {
                Text(stringResource(R.string.empty_tasks))
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.items, key = { it.id }) { item ->
                    TodoItemRow(item, enabled, { onToggle(item.id) }, { onDelete(item.id) }, {
                        editingId = item.id
                        editTitle = item.title
                    })
                }
            }
        }
    }
    editingId?.let { id ->
        AlertDialog(onDismissRequest = { if (!state.busy) editingId = null },
            title = { Text(stringResource(R.string.edit_task)) },
            text = {
                Column {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it },
                        enabled = enabled, label = { Text(stringResource(R.string.task_title)) })
                    if (state.saveFailed) Text(stringResource(R.string.save_failed))
                }
            },
            confirmButton = {
                TextButton(enabled = enabled && editTitle.isNotBlank(), onClick = {
                    onRename(id, editTitle) { editingId = null }
                }) { Text(stringResource(R.string.save)) }
            }, dismissButton = {
                TextButton(enabled = !state.busy, onClick = { editingId = null }) { Text(stringResource(R.string.cancel)) }
            })
    }
}

@Composable
private fun TodoItemRow(item: TodoItem, enabled: Boolean, onToggle: () -> Unit,
                        onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.completed, onCheckedChange = { onToggle() }, enabled = enabled)
                Text(item.title, modifier = Modifier.weight(1f),
                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None)
            }
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = onEdit, enabled = enabled) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = onDelete, enabled = enabled) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}
