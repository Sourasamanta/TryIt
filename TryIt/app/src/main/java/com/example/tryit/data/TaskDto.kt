package com.example.tryit.data

data class TaskCardDto(
    val id: String = "",
    val title: String = ""
)

data class TaskListDto(
    val id: String = "",
    val name: String = "",
    val colorArgb: Long = 0xFFFFFFFF, // ✅ Changed to Int (proper ARGB format)
    val cards: List<TaskCardDto> = emptyList(),
    val boardId: String = ""
)