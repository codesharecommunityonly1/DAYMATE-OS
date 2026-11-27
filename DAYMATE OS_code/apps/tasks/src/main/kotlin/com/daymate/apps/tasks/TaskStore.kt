package com.daymate.apps.tasks

enum class TaskState {
    OPEN,
    DONE,
    CANCELLED,
}

data class TaskItem(
    val id: String,
    val title: String,
    val dueAtMillis: Long?,
    val state: TaskState = TaskState.OPEN,
) {
    init {
        require(id.isNotBlank()) { "task id must not be blank" }
        require(title.isNotBlank()) { "task title must not be blank" }
        require(dueAtMillis == null || dueAtMillis > 0L) { "due time must be positive" }
    }
}

class TaskStore {
    private val tasks = LinkedHashMap<String, TaskItem>()

    fun add(task: TaskItem): Boolean {
        if (tasks.containsKey(task.id)) return false
        tasks[task.id] = task
        return true
    }

    fun transition(id: String, state: TaskState): Boolean {
        val current = tasks[id] ?: return false
        if (current.state == state) return false
        tasks[id] = current.copy(state = state)
        return true
    }

    fun all(): List<TaskItem> = tasks.values.toList()
}
