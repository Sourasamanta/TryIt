package com.example.tryit.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.tryit.FireStore.BoardFirestoreManager
import com.example.tryit.FireStore.CardFirestoreManager
import com.example.tryit.FireStore.FirestoreManager
import com.example.tryit.FireStore.TaskFirestoreManager
import com.google.firebase.firestore.FirebaseFirestore

data class AssignedCardUi(
    val cardId: String,
    val title: String,
    val color: Color,
    val boardId: String,
    val taskListId: String,
    val createdBy: String = "",          // UID
    val createdByName: String = "Unknown"
)

data class AssignedTaskListUi(
    val taskListId: String,
    val taskListName: String,
    val taskListColor: Color,
    val cards: List<AssignedCardUi>
)

data class AssignedBoardUi(
    val boardId: String,
    val boardName: String,
    val boardImage: String = "",
    val createdBy: String = "",          // UID
    val createdByName: String = "Unknown",
    val lists: List<AssignedTaskListUi>
)

class AssignedWorkViewModel : ViewModel() {

    private val cardManager = CardFirestoreManager()
    private val boardManager = BoardFirestoreManager()
    private val taskManager = TaskFirestoreManager()
    private val userManager = FirestoreManager() // UserDb manager

    private val _assignedBoards = mutableStateOf<List<AssignedBoardUi>>(emptyList())
    val assignedBoards: State<List<AssignedBoardUi>> = _assignedBoards

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    private val nameCache = mutableMapOf<String, String>()

    fun loadAssignedWork(email: String) {
        if (email.isBlank()) return

        _isLoading.value = true
        _errorMessage.value = null

        cardManager.getCardsAssignedToUser(
            email = email,
            onSuccess = { assignedCards ->
                if (assignedCards.isEmpty()) {
                    _assignedBoards.value = emptyList()
                    _isLoading.value = false
                    return@getCardsAssignedToUser
                }

                // Preload creator names for all card creators (UIDs)
                val creatorIds = assignedCards.map { it.createdBy }.filter { it.isNotBlank() }.toSet()

                fetchNames(creatorIds) { creatorNameMap ->
                    val byBoard = assignedCards.groupBy { it.boardId }

                    val finalBoards = mutableListOf<AssignedBoardUi>()
                    var pendingBoards = byBoard.size

                    if (pendingBoards == 0) {
                        _assignedBoards.value = emptyList()
                        _isLoading.value = false
                        return@fetchNames
                    }

                    byBoard.forEach { (boardId, boardCards) ->
                        boardManager.getBoardById(
                            boardId = boardId,
                            onSuccess = { board ->
                                if (board == null) {
                                    pendingBoards--
                                    if (pendingBoards == 0) finish(finalBoards)
                                    return@getBoardById
                                }

                                val byList = boardCards.groupBy { it.taskListId }
                                val finalLists = mutableListOf<AssignedTaskListUi>()
                                var pendingLists = byList.size

                                if (pendingLists == 0) {
                                    pendingBoards--
                                    if (pendingBoards == 0) finish(finalBoards)
                                    return@getBoardById
                                }

                                // Fetch board creator name (UID -> name)
                                fetchNames(setOf(board.createdBy)) { boardCreatorMap ->
                                    val boardCreatorName = boardCreatorMap[board.createdBy] ?: "Unknown"

                                    byList.forEach { (taskListId, listCards) ->
                                        taskManager.getTaskListById(
                                            taskListId = taskListId,
                                            onSuccess = { listDto ->
                                                if (listDto != null) {
                                                    val listColor = listDto.colorArgb.toIntOrWhite()

                                                    val uiCards = listCards.map { card ->
                                                        val cardColor = card.listColorArgb.toIntOrWhite()
                                                        val createdByName = creatorNameMap[card.createdBy] ?: "Unknown"

                                                        AssignedCardUi(
                                                            cardId = card.cardId,
                                                            title = card.cardTitle,
                                                            color = cardColor,
                                                            boardId = card.boardId,
                                                            taskListId = card.taskListId,
                                                            createdBy = card.createdBy,
                                                            createdByName = createdByName
                                                        )
                                                    }.sortedBy { it.title.trim().lowercase() }

                                                    finalLists.add(
                                                        AssignedTaskListUi(
                                                            taskListId = taskListId,
                                                            taskListName = listDto.name,
                                                            taskListColor = listColor,
                                                            cards = uiCards
                                                        )
                                                    )
                                                }

                                                pendingLists--
                                                if (pendingLists == 0) {
                                                    if (finalLists.isNotEmpty()) {
                                                        finalBoards.add(
                                                            AssignedBoardUi(
                                                                boardId = boardId,
                                                                boardName = board.name,
                                                                boardImage = board.image,
                                                                createdBy = board.createdBy,
                                                                createdByName = boardCreatorName,
                                                                lists = finalLists.sortedBy { it.taskListName }
                                                            )
                                                        )
                                                    }

                                                    pendingBoards--
                                                    if (pendingBoards == 0) finish(finalBoards)
                                                }
                                            },
                                            onFailure = { e ->
                                                _errorMessage.value = e.message ?: "Failed to load task list"

                                                pendingLists--
                                                if (pendingLists == 0) {
                                                    if (finalLists.isNotEmpty()) {
                                                        finalBoards.add(
                                                            AssignedBoardUi(
                                                                boardId = boardId,
                                                                boardName = board.name,
                                                                boardImage = board.image,
                                                                createdBy = board.createdBy,
                                                                createdByName = boardCreatorName,
                                                                lists = finalLists.sortedBy { it.taskListName }
                                                            )
                                                        )
                                                    }

                                                    pendingBoards--
                                                    if (pendingBoards == 0) finish(finalBoards)
                                                }
                                            }
                                        )
                                    }
                                }
                            },
                            onFailure = { e ->
                                _errorMessage.value = e.message ?: "Failed to load board"
                                pendingBoards--
                                if (pendingBoards == 0) finish(finalBoards)
                            }
                        )
                    }
                }
            },
            onFailure = { e ->
                _errorMessage.value = e.message ?: "Failed to load assigned cards"
                _isLoading.value = false
            }
        )
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun finish(finalBoards: List<AssignedBoardUi>) {
        _assignedBoards.value = finalBoards.sortedBy { it.boardName }
        _isLoading.value = false
    }

    private fun fetchNames(uids: Set<String>, onDone: (Map<String, String>) -> Unit) {
        val valid = uids.filter { it.isNotBlank() }.toSet()
        if (valid.isEmpty()) {
            onDone(emptyMap())
            return
        }

        val missing = valid.filter { it !in nameCache }.toSet()
        if (missing.isEmpty()) {
            onDone(valid.associateWith { nameCache[it] ?: "Unknown" })
            return
        }

        var pending = missing.size

        missing.forEach { uid ->
            userManager.getUserNameById(
                uid = uid,
                onSuccess = { name ->
                    nameCache[uid] = name
                    pending--
                    if (pending == 0) {
                        onDone(valid.associateWith { nameCache[it] ?: "Unknown" })
                    }
                },
                onFailure = {
                    nameCache[uid] = "Unknown"
                    pending--
                    if (pending == 0) {
                        onDone(valid.associateWith { nameCache[it] ?: "Unknown" })
                    }
                }
            )
        }
    }

    private fun Long.toIntOrWhite(): Color {
        return try {
            Color(this.toInt())
        } catch (_: Exception) {
            Color.White
        }
    }
}