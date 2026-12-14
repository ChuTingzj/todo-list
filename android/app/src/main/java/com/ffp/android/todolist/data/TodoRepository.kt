package com.ffp.android.todolist.data

import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

 data class TodoItem(val id: String, val title: String, val completed: Boolean = false)

interface TodoRepository {
    fun load(): List<TodoItem>
    fun save(items: List<TodoItem>)
}

class FileTodoRepository(directory: File) : TodoRepository {
    private val file = AtomicFile(File(directory, "todos.json"))

    override fun load(): List<TodoItem> {
        val bytes = try {
            file.openRead().use { it.readBytes() }
        } catch (error: java.io.FileNotFoundException) {
            return emptyList()
        }
        val array = JSONArray(bytes.toString(Charsets.UTF_8))
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            TodoItem(item.getString("id"), item.getString("title"), item.getBoolean("completed"))
        }
    }

    override fun save(items: List<TodoItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("title", item.title).put("completed", item.completed))
        }
        val output = file.startWrite()
        try {
            output.write(array.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }
}

fun newTodo(title: String): TodoItem? = title.trim().takeIf { it.isNotEmpty() }
    ?.let { TodoItem(UUID.randomUUID().toString(), it) }
