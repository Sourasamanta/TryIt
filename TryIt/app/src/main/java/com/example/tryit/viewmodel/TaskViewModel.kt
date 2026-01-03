package com.example.tryit.viewmodel

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import com.example.tryit.FireStore.CardFirestoreManager
import com.example.tryit.FireStore.TaskFirestoreManager
import com.example.tryit.Screens.TaskCard
import com.example.tryit.Screens.TaskList
import com.example.tryit.data.TaskCardDto
import com.example.tryit.data.toDto
import com.example.tryit.data.toUi

class TaskViewModel(
    private val firestore: TaskFirestoreManager = TaskFirestoreManager(),
    private val cardManager: CardFirestoreManager = CardFirestoreManager()
) : ViewModel() {

    private val TAG = "TaskViewModel"

    private val _taskLists = mutableStateOf<List<TaskList>>(emptyList())
    val taskLists: State<List<TaskList>> = _taskLists

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    // ---------- LOAD TASK LISTS ----------
    fun loadTaskLists(boardId: String) {
        _isLoading.value = true
        firestore.getTaskListsForBoard(
            boardId = boardId,
            onSuccess = { dtoList ->
                val taskLists = dtoList.map { it.toUi() }
                _taskLists.value = taskLists
                _isLoading.value = false
                Log.d(TAG, "Loaded ${dtoList.size} task lists for board: $boardId")

                // Load all card colors in one batch
                loadAllCardColors(boardId)
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to load task lists: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error loading task lists: ${exception.message}")
            }
        )
    }

    // ---------- LOAD ALL CARD COLORS FOR THE BOARD ----------
    private fun loadAllCardColors(boardId: String) {
        cardManager.getCardsForBoard(
            boardId = boardId,
            onSuccess = { cards ->
                Log.d(TAG, "Loaded ${cards.size} cards with colors for board: $boardId")

                // Log each card's color for debugging
                cards.forEach { card ->
                    Log.d(TAG, "Card ${card.cardId}: title=${card.cardTitle}, colorArgb=${card.listColorArgb}, color=${card.listColor}")
                }

                // Create a map of cardId to color for quick lookup
                val cardColorMap = cards.associate { it.cardId to it.listColor }

                // Update all cards with their colors
                _taskLists.value = _taskLists.value.map { taskList ->
                    val updatedCards = taskList.cards.map { card ->
                        val color = cardColorMap[card.id] ?: Color.White
                        Log.d(TAG, "Updating card ${card.id} in UI with color: $color")
                        card.copy(color = color)
                    }
                    taskList.copy(cards = updatedCards)
                }

                Log.d(TAG, "Updated all card colors from Firestore")
            },
            onFailure = { exception ->
                Log.e(TAG, "Failed to load card colors: ${exception.message}")
            }
        )
    }

    // ---------- HELPER: UPDATE SINGLE CARD COLOR ----------
    private fun updateSingleCardColor(taskListId: String, cardId: String, newColor: Color) {
        _taskLists.value = _taskLists.value.map { taskList ->
            if (taskList.id == taskListId) {
                val updatedCards = taskList.cards.map { card ->
                    if (card.id == cardId) {
                        card.copy(color = newColor)
                    } else {
                        card
                    }
                }
                taskList.copy(cards = updatedCards)
            } else {
                taskList
            }
        }
    }

    // ---------- ADD LIST ----------
    fun addTaskList(taskList: TaskList, boardId: String) {
        if (taskList.name.isBlank()) {
            _errorMessage.value = "Task list name cannot be empty"
            return
        }

        _isLoading.value = true
        firestore.createTaskList(
            taskList = taskList.toDto(boardId),
            onSuccess = { docId ->
                _taskLists.value = _taskLists.value + taskList.copy(id = docId)
                _isLoading.value = false
                Log.d(TAG, "Task list created: $docId")
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to create task list: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error creating task list: ${exception.message}")
            }
        )
    }

    // ---------- DELETE LIST WITH CASCADE ----------
    fun deleteTaskList(taskListId: String) {
        _isLoading.value = true

        // First delete all cards in this task list
        cardManager.deleteCardsForTaskList(
            taskListId = taskListId,
            onSuccess = {
                Log.d(TAG, "Cards deleted for task list: $taskListId")

                // Then delete the task list itself
                firestore.deleteTaskList(
                    taskListId,
                    onSuccess = {
                        _taskLists.value = _taskLists.value.filterNot { it.id == taskListId }
                        _isLoading.value = false
                        Log.d(TAG, "Task list deleted: $taskListId")
                    },
                    onFailure = { exception ->
                        _errorMessage.value = "Failed to delete task list: ${exception.message}"
                        _isLoading.value = false
                        Log.e(TAG, "Error deleting task list: ${exception.message}")
                    }
                )
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to delete cards: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error deleting cards: ${exception.message}")
            }
        )
    }

    // ---------- EDIT LIST ----------
    fun updateTaskList(taskList: TaskList) {
        if (taskList.name.isBlank()) {
            _errorMessage.value = "Task list name cannot be empty"
            return
        }

        _isLoading.value = true
        firestore.updateTaskList(
            taskList.id,
            mapOf(
                "name" to taskList.name,
                "colorArgb" to taskList.color.toArgb().toLong()
            ),
            onSuccess = {
                _taskLists.value = _taskLists.value.map {
                    if (it.id == taskList.id) taskList else it
                }
                _isLoading.value = false
                Log.d(TAG, "Task list updated: ${taskList.id}")
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to update task list: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error updating task list: ${exception.message}")
            }
        )
    }

    // ---------- ADD CARD (UPDATED WITH COLOR) ----------
    fun addCard(taskListId: String, firestoreCardId: String, title: String, color: Color) {
        val list = _taskLists.value.firstOrNull { it.id == taskListId }
        if (list == null) {
            _errorMessage.value = "Task list not found"
            Log.e(TAG, "Task list not found: $taskListId")
            return
        }

        val newCard = TaskCard(id = firestoreCardId, title = title, color = color)
        val updatedCards = list.cards + newCard

        _isLoading.value = true
        firestore.addCard(
            taskListId,
            updatedCards.map { TaskCardDto(it.id, it.title) },
            onSuccess = {
                _taskLists.value = _taskLists.value.map {
                    if (it.id == taskListId) it.copy(cards = updatedCards) else it
                }
                _isLoading.value = false
                Log.d(TAG, "Card added to task list: $taskListId")
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to add card: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error adding card: ${exception.message}")
            }
        )
    }

    // ---------- DELETE CARD ----------
    fun deleteCard(taskListId: String, cardId: String) {
        val list = _taskLists.value.firstOrNull { it.id == taskListId }
        if (list == null) {
            _errorMessage.value = "Task list not found"
            Log.e(TAG, "Task list not found: $taskListId")
            return
        }

        val updatedCards = list.cards.filterNot { it.id == cardId }

        _isLoading.value = true

        // First delete the card from Firestore Cards collection
        cardManager.deleteCard(
            cardId = cardId,
            onSuccess = {
                Log.d(TAG, "Card document deleted: $cardId")

                // Then update the task list to remove card reference
                firestore.deleteCard(
                    taskListId,
                    updatedCards.map { TaskCardDto(it.id, it.title) },
                    onSuccess = {
                        _taskLists.value = _taskLists.value.map {
                            if (it.id == taskListId) it.copy(cards = updatedCards) else it
                        }
                        _isLoading.value = false
                        Log.d(TAG, "Card removed from task list: $taskListId")
                    },
                    onFailure = { exception ->
                        _errorMessage.value = "Failed to remove card from list: ${exception.message}"
                        _isLoading.value = false
                        Log.e(TAG, "Error removing card from list: ${exception.message}")
                    }
                )
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to delete card: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error deleting card: ${exception.message}")
            }
        )
    }

    // ---------- NEW: UPDATE CARDS FROM FIRESTORE (FOR REAL-TIME SYNC) ----------
    fun updateCardsFromFirestore(updatedCards: List<CardDetail>) {
        val updatedLists = _taskLists.value.map { taskList ->
            val updatedTaskCards = taskList.cards.map { taskCard ->
                // Find matching card from Firestore
                val firestoreCard = updatedCards.find { it.cardId == taskCard.id }
                if (firestoreCard != null) {
                    // Only update if the color has actually changed
                    val newColor = firestoreCard.listColor
                    if (taskCard.color != newColor) {
                        Log.d(TAG, "Updating card ${taskCard.id} color from ${taskCard.color} to $newColor")
                        taskCard.copy(
                            title = firestoreCard.cardTitle,
                            color = newColor
                        )
                    } else {
                        taskCard
                    }
                } else {
                    taskCard
                }
            }
            taskList.copy(cards = updatedTaskCards)
        }
        _taskLists.value = updatedLists
        Log.d(TAG, "Updated cards from Firestore: ${updatedCards.size} cards")
    }

    // ---------- CLEAR ERROR ----------
    fun clearError() {
        _errorMessage.value = null
    }

    // ---------- CLEAR ON VIEWMODEL DESTRUCTION ----------
    override fun onCleared() {
        super.onCleared()
        Log.d(TAG, "TaskViewModel cleared")
    }
}