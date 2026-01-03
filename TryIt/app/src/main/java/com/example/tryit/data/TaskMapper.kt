package com.example.tryit.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.tryit.Screens.TaskCard
import com.example.tryit.Screens.TaskList

/**
 * Convert UI TaskList to Firestore DTO
 * Uses toArgb() for proper color conversion
 */
fun TaskList.toDto(boardId: String): TaskListDto =
    TaskListDto(
        id = id,
        name = name,
        colorArgb = color.toArgb().toLong(), // ✅ Fixed: Convert Color to ARGB Int, then to Long
        cards = cards.map { TaskCardDto(it.id, it.title) },
        boardId = boardId
    )

/**
 * Convert Firestore DTO to UI TaskList
 * Converts Long back to Color properly
 */
fun TaskListDto.toUi(): TaskList =
    TaskList(
        id = id,
        name = name,
        color = Color(colorArgb.toInt()), // ✅ Fixed: Convert Long to Int, then to Color
        cards = cards.map { TaskCard(it.id, it.title) }
    )