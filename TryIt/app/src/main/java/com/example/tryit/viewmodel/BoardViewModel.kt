package com.example.tryit.viewmodel

import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.tryit.data.BoardData
import com.example.tryit.FireStore.BoardFirestoreManager
import com.example.tryit.FireStore.CardFirestoreManager
import com.example.tryit.FireStore.TaskFirestoreManager
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.example.tryit.storage.FirebaseStorageManager

class BoardViewModel : ViewModel() {

    private val boardManager = BoardFirestoreManager()
    private val taskManager = TaskFirestoreManager()
    private val cardManager = CardFirestoreManager()

    private val _boards = mutableStateOf<List<BoardData>>(emptyList())
    val boards: State<List<BoardData>> = _boards

    val boardId = mutableStateOf("")

    private val _currentBoard = mutableStateOf(BoardData())
    val currentBoard: State<BoardData> = _currentBoard

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    // -------- UPDATE CURRENT BOARD --------
    fun updateName(name: String) {
        _currentBoard.value = _currentBoard.value.copy(name = name)
    }

    fun updateImage(image: String) {
        _currentBoard.value = _currentBoard.value.copy(image = image)
    }

    // ✅ FIXED: Now takes userId instead of name
    fun updateCreatedBy(userId: String) {
        _currentBoard.value = _currentBoard.value.copy(createdBy = userId)
    }

    // Add userId to assignedTo list
    fun updateAssignedTo(userId: String) {
        val updatedList = ArrayList(_currentBoard.value.assignedTo)
        if (!updatedList.contains(userId)) {
            updatedList.add(userId)
        }
        _currentBoard.value = _currentBoard.value.copy(assignedTo = updatedList)
    }

    // -------- SAVE BOARD TO FIRESTORE --------
    fun saveBoard(
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val board = _currentBoard.value

        if (board.name.isBlank()) {
            val exception = Exception("Board name cannot be empty")
            _errorMessage.value = exception.message
            onFailure(exception)
            return
        }

        _isLoading.value = true

        boardManager.createBoard(
            board = board,
            onSuccess = { documentId ->
                Log.d("BoardVM", "Board saved with ID: $documentId")
                boardId.value = documentId
                val newBoard = board.copy(id = documentId)
                _boards.value = _boards.value + newBoard
                _currentBoard.value = BoardData() // reset
                _isLoading.value = false
                onSuccess()
            },
            onFailure = { exception ->
                Log.e("BoardVM", "Error saving board: ${exception.message}")
                _errorMessage.value = "Failed to create board: ${exception.message}"
                _isLoading.value = false
                onFailure(exception)
            }
        )
    }

    // -------- FETCH BOARDS FOR USER --------
    fun loadBoardsForUser(userId: String) {
        _isLoading.value = true

        boardManager.getBoardsAssignedToUser(
            userId = userId,
            onSuccess = { fetchedBoards ->
                _boards.value = fetchedBoards
                _isLoading.value = false
                Log.d("BoardVM", "Loaded ${fetchedBoards.size} boards")
            },
            onFailure = { exception ->
                Log.e("BoardVM", "Error loading boards: ${exception.message}")
                _errorMessage.value = "Failed to load boards: ${exception.message}"
                _isLoading.value = false
            }
        )
    }

    // -------- DELETE BOARD WITH CASCADE --------
    fun deleteBoard(board: BoardData) {
        _isLoading.value = true

        viewModelScope.launch {
            try {
                // Step 1: Delete all cards for this board
                cardManager.deleteCardsForBoard(
                    boardId = board.id,
                    onSuccess = {
                        Log.d("BoardVM", "Cards deleted for board: ${board.id}")

                        // Step 2: Delete all task lists for this board
                        taskManager.deleteTaskListsForBoard(
                            boardId = board.id,
                            onSuccess = {
                                Log.d("BoardVM", "Task lists deleted for board: ${board.id}")

                                // Step 3: Delete board image from storage (if exists)
                                if (board.image.isNotEmpty()) {
                                    viewModelScope.launch {
                                        try {
                                            FirebaseStorageManager.deleteImage(board.image)
                                            Log.d("BoardVM", "Image deleted for board: ${board.id}")
                                        } catch (e: Exception) {
                                            Log.e("BoardVM", "Image delete failed: ${e.message}")
                                            // Continue with board deletion even if image deletion fails
                                        }

                                        // Step 4: Delete the board document
                                        deleteBoardDocument(board)
                                    }
                                } else {
                                    // No image to delete, proceed to delete board
                                    deleteBoardDocument(board)
                                }
                            },
                            onFailure = { exception ->
                                Log.e("BoardVM", "Failed to delete task lists: ${exception.message}")
                                _errorMessage.value = "Failed to delete task lists: ${exception.message}"
                                _isLoading.value = false
                            }
                        )
                    },
                    onFailure = { exception ->
                        Log.e("BoardVM", "Failed to delete cards: ${exception.message}")
                        _errorMessage.value = "Failed to delete cards: ${exception.message}"
                        _isLoading.value = false
                    }
                )
            } catch (e: Exception) {
                Log.e("BoardVM", "Error during board deletion: ${e.message}")
                _errorMessage.value = "Error deleting board: ${e.message}"
                _isLoading.value = false
            }
        }
    }

    // Helper function to delete board document
    private fun deleteBoardDocument(board: BoardData) {
        boardManager.deleteBoard(
            boardId = board.id,
            onSuccess = {
                _boards.value = _boards.value.filterNot { it.id == board.id }
                _isLoading.value = false
                Log.d("BoardVM", "Board deleted successfully: ${board.id}")
            },
            onFailure = { exception ->
                Log.e("BoardVM", "Failed to delete board: ${exception.message}")
                _errorMessage.value = "Failed to delete board: ${exception.message}"
                _isLoading.value = false
            }
        )
    }

    // -------- CLEAR ERROR --------
    fun clearError() {
        _errorMessage.value = null
    }

    // -------- CLEAR ON VIEWMODEL DESTRUCTION --------
    override fun onCleared() {
        super.onCleared()
        Log.d("BoardVM", "BoardViewModel cleared")
    }
}