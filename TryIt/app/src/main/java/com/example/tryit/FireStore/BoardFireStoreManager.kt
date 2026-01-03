package com.example.tryit.FireStore

import android.util.Log
import com.example.tryit.data.BoardData
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore

class BoardFirestoreManager {

    private val TAG = "BoardFirestore"
    private val db: FirebaseFirestore = Firebase.firestore
    private val collectionName = "Boards"

    // -------- CREATE BOARD --------
    fun createBoard(
        board: BoardData,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .add(board)
            .addOnSuccessListener { documentReference ->
                val documentId = documentReference.id
                Log.d(TAG, "Board stored successfully with ID: $documentId")
                onSuccess(documentId)
            }
            .addOnFailureListener {
                Log.e(TAG, "Error creating board: ${it.message}")
                onFailure(it)
            }
    }

    // -------- GET BOARDS FOR USER --------
    fun getBoardsAssignedToUser(
        userId: String,
        onSuccess: (List<BoardData>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .whereArrayContains("assignedTo", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val boards = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(BoardData::class.java)?.copy(id = doc.id)
                }
                Log.d(TAG, "Fetched ${boards.size} boards for user: $userId")
                onSuccess(boards)
            }
            .addOnFailureListener {
                Log.e(TAG, "Error fetching boards: ${it.message}")
                onFailure(it)
            }
    }

    // -------- GET BOARD BY ID --------
    fun getBoardById(
        boardId: String,
        onSuccess: (BoardData?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .document(boardId)
            .get()
            .addOnSuccessListener { document ->
                val board = document.toObject(BoardData::class.java)?.copy(id = document.id)
                Log.d(TAG, "Board fetched successfully: $boardId")
                onSuccess(board)
            }
            .addOnFailureListener {
                Log.e(TAG, "Error fetching board: ${it.message}")
                onFailure(it)
            }
    }

    // -------- CHECK IF USER IS BOARD CREATOR --------
    fun isUserBoardCreator(
        boardId: String,
        userId: String,
        onResult: (Boolean) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        getBoardById(
            boardId = boardId,
            onSuccess = { board ->
                val isCreator = board?.createdBy == userId
                Log.d(TAG, "User $userId is creator of board $boardId: $isCreator")
                onResult(isCreator)
            },
            onFailure = onFailure
        )
    }

    // -------- CHECK IF USER HAS ACCESS TO BOARD --------
    fun hasUserAccessToBoard(
        boardId: String,
        userId: String,
        onResult: (Boolean) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        getBoardById(
            boardId = boardId,
            onSuccess = { board ->
                val hasAccess = board?.assignedTo?.contains(userId) == true || board?.createdBy == userId
                Log.d(TAG, "User $userId has access to board $boardId: $hasAccess")
                onResult(hasAccess)
            },
            onFailure = onFailure
        )
    }

    // -------- DELETE BOARD --------
    fun deleteBoard(
        boardId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .document(boardId)
            .delete()
            .addOnSuccessListener {
                Log.d(TAG, "Board deleted successfully: $boardId")
                onSuccess()
            }
            .addOnFailureListener {
                Log.e(TAG, "Error deleting board: ${it.message}")
                onFailure(it)
            }
    }
}