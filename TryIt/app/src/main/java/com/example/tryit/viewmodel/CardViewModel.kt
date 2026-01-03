package com.example.tryit.viewmodel

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshots.toInt
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.tryit.FireStore.CardFirestoreManager
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import androidx.compose.ui.graphics.toArgb

private const val TAG = "CardDetail"

@IgnoreExtraProperties // Tell Firestore to ignore unknown fields
data class CardDetail(
    val cardId: String = "",
    val cardTitle: String = "",
    val description: String = "",
    val assignedTo: List<String> = emptyList(),
    val selectedDate: String = "",
    val listColorArgb: Long = 0xFFFFFFFFL, // Stored as unsigned ARGB
    val boardId: String = "",
    val taskListId: String = "",
    val createdBy: String = ""
) {
    // Computed property - not stored in Firestore
    @get:Exclude
    val listColor: Color
        get() {
            return try {
                val colorInt = (listColorArgb and 0xFFFFFFFF).toInt()
                val color = Color(colorInt)
                Log.d(TAG, "Color loaded for card $cardId: ARGB=$listColorArgb -> Color=$color")
                color
            } catch (e: Exception) {
                Log.e(TAG, "Color invalid ($listColorArgb) for card $cardId, using white", e)
                Color.White
            }
        }

    companion object {
        fun create(
            cardId: String = "",
            cardTitle: String = "",
            description: String = "",
            assignedTo: List<String> = emptyList(),
            selectedDate: String = "",
            listColor: Color,
            boardId: String = "",
            taskListId: String = "",
            createdBy: String = ""
        ): CardDetail {
            val argbLong = try {
                // Store only the lower 32 bits (unsigned ARGB)
                (listColor.toArgb() and 0xFFFFFFFF.toInt()).toLong()
            } catch (e: Exception) {
                Log.e(TAG, "Error converting color", e)
                0xFFFFFFFFL // Default to white
            }

            Log.d(TAG, "Creating card with color ARGB: $argbLong (Color: $listColor)")

            return CardDetail(
                cardId = cardId,
                cardTitle = cardTitle,
                description = description,
                assignedTo = assignedTo,
                selectedDate = selectedDate,
                listColorArgb = argbLong,
                boardId = boardId,
                taskListId = taskListId,
                createdBy = createdBy
            )
        }
    }
}

// Helper to convert Color to Long for saving
fun Color.toArgbLong(): Long {
    return try {
        (this.toArgb() and 0xFFFFFFFF.toInt()).toLong()
    } catch (e: Exception) {
        Log.e(TAG, "Error in toArgbLong", e)
        0xFFFFFFFFL // White default
    }
}


class CardViewModel : ViewModel() {
    private val cardFirestoreManager = CardFirestoreManager()
    private val TAG = "CardViewModel"

    private val _currentCard = mutableStateOf<CardDetail?>(null)
    val currentCard: State<CardDetail?> = _currentCard

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    private var cardListener: ListenerRegistration? = null

    fun setCardDetail(
        cardId: String,
        cardTitle: String,
        listColor: Color,
        boardId: String = "",
        taskListId: String = "",
        createdBy: String = ""
    ) {
        if (cardId.isNotEmpty()) {
            loadCardById(cardId)
        } else {
            _currentCard.value = CardDetail.create(
                cardId = cardId,
                cardTitle = cardTitle,
                listColor = listColor,
                boardId = boardId,
                taskListId = taskListId,
                createdBy = createdBy
            )
        }
    }

    fun loadCardById(cardId: String) {
        _isLoading.value = true
        cardFirestoreManager.getCardById(
            cardId = cardId,
            onSuccess = { card ->
                _currentCard.value = card
                _isLoading.value = false
                Log.d(TAG, "Card loaded: ${card?.cardTitle}, color: ${card?.listColorArgb}")
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to load card: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error loading card: ${exception.message}")
            }
        )
    }

    fun createCard(
        cardDetail: CardDetail,
        onSuccess: (String) -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        if (cardDetail.cardTitle.isBlank()) {
            val exception = Exception("Card title cannot be empty")
            _errorMessage.value = exception.message
            onFailure(exception)
            return
        }

        _isLoading.value = true
        Log.d(TAG, "Creating card with color: ${cardDetail.listColorArgb}")

        cardFirestoreManager.createCard(
            card = cardDetail,
            onSuccess = { documentId ->
                _currentCard.value = cardDetail.copy(cardId = documentId)
                _isLoading.value = false
                Log.d(TAG, "Card created: $documentId")
                onSuccess(documentId)
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to create card: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error creating card: ${exception.message}")
                onFailure(exception)
            }
        )
    }

    fun updateCardDetail(
        cardDetail: CardDetail,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        if (cardDetail.cardId.isEmpty()) {
            createCard(cardDetail, onSuccess = { onSuccess() }, onFailure = onFailure)
            return
        }

        if (cardDetail.cardTitle.isBlank()) {
            val exception = Exception("Card title cannot be empty")
            _errorMessage.value = exception.message
            onFailure(exception)
            return
        }

        _isLoading.value = true
        Log.d(TAG, "Updating card with color: ${cardDetail.listColorArgb}")

        cardFirestoreManager.updateCard(
            cardId = cardDetail.cardId,
            card = cardDetail,
            onSuccess = {
                _currentCard.value = cardDetail
                _isLoading.value = false
                Log.d(TAG, "Card updated: ${cardDetail.cardId}")
                onSuccess()
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to update card: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error updating card: ${exception.message}")
                onFailure(exception)
            }
        )
    }

    fun deleteCard(
        cardId: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        _isLoading.value = true
        cardFirestoreManager.deleteCard(
            cardId = cardId,
            onSuccess = {
                if (_currentCard.value?.cardId == cardId) {
                    _currentCard.value = null
                }
                _isLoading.value = false
                Log.d(TAG, "Card deleted: $cardId")
                onSuccess()
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to delete card: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error deleting card: ${exception.message}")
                onFailure(exception)
            }
        )
    }

    fun getCardsForTaskList(
        taskListId: String,
        onSuccess: (List<CardDetail>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        _isLoading.value = true
        cardFirestoreManager.getCardsForTaskList(
            taskListId = taskListId,
            onSuccess = { cards ->
                _isLoading.value = false
                Log.d(TAG, "Loaded ${cards.size} cards for task list: $taskListId")
                onSuccess(cards)
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to load cards: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error loading cards: ${exception.message}")
                onFailure(exception)
            }
        )
    }

    fun startListeningToCards(
        taskListId: String,
        onCardsChanged: (List<CardDetail>) -> Unit
    ) {
        cardListener?.remove()
        cardListener = cardFirestoreManager.listenToCardsForTaskList(
            taskListId = taskListId,
            onCardsChanged = onCardsChanged,
            onFailure = { exception ->
                _errorMessage.value = "Failed to listen to cards: ${exception.message}"
                Log.e(TAG, "Error listening to cards: ${exception.message}")
            }
        )
    }

    // NEW: Load all cards for a board (one-time load)
    fun loadCardsForBoard(
        boardId: String,
        onSuccess: (List<CardDetail>) -> Unit
    ) {
        _isLoading.value = true
        cardFirestoreManager.getCardsForBoard(
            boardId = boardId,
            onSuccess = { cards ->
                _isLoading.value = false
                Log.d(TAG, "Loaded ${cards.size} cards for board: $boardId")
                onSuccess(cards)
            },
            onFailure = { exception ->
                _errorMessage.value = "Failed to load cards: ${exception.message}"
                _isLoading.value = false
                Log.e(TAG, "Error loading cards for board: ${exception.message}")
            }
        )
    }

    // NEW: Listen to all cards for a board
    fun startListeningToCardsForBoard(
        boardId: String,
        onCardsChanged: (List<CardDetail>) -> Unit
    ) {
        cardListener?.remove()
        cardListener = cardFirestoreManager.listenToCardsForBoard(
            boardId = boardId,
            onCardsChanged = onCardsChanged,
            onFailure = { exception ->
                _errorMessage.value = "Failed to listen to cards: ${exception.message}"
                Log.e(TAG, "Error listening to cards for board: ${exception.message}")
            }
        )
    }

    fun stopListeningToCards() {
        cardListener?.remove()
        cardListener = null
        Log.d(TAG, "Stopped listening to cards")
    }

    fun clearCardDetail() { _currentCard.value = null }
    fun clearError() { _errorMessage.value = null }

    override fun onCleared() {
        super.onCleared()
        stopListeningToCards()
        Log.d(TAG, "CardViewModel cleared")
    }
}