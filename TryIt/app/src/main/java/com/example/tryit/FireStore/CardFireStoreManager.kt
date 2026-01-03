package com.example.tryit.FireStore

import android.util.Log
import com.example.tryit.viewmodel.CardDetail
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore

class CardFirestoreManager {

    private val TAG = "CardFirestore"
    private val db: FirebaseFirestore = Firebase.firestore
    private val collectionName = "Cards"

    // -------- CREATE CARD --------
    fun createCard(
        card: CardDetail,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cardMap = hashMapOf<String, Any>(
            "cardTitle" to card.cardTitle,
            "description" to card.description,
            "assignedTo" to card.assignedTo,
            "selectedDate" to card.selectedDate,
            "listColorArgb" to card.listColorArgb,
            "boardId" to card.boardId,
            "taskListId" to card.taskListId,
            "createdBy" to card.createdBy
        )

        Log.d(TAG, "Creating card: $cardMap")

        db.collection(collectionName)
            .add(cardMap)
            .addOnSuccessListener { documentReference ->
                val documentId = documentReference.id
                Log.d(TAG, "Card stored successfully with ID: $documentId")
                onSuccess(documentId)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error creating card: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- UPDATE CARD --------
    fun updateCard(
        cardId: String,
        card: CardDetail,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cardMap = hashMapOf<String, Any>(
            "cardTitle" to card.cardTitle,
            "description" to card.description,
            "assignedTo" to card.assignedTo,
            "selectedDate" to card.selectedDate,
            "listColorArgb" to card.listColorArgb,
            "boardId" to card.boardId,
            "taskListId" to card.taskListId,
            "createdBy" to card.createdBy
        )

        db.collection(collectionName)
            .document(cardId)
            .set(cardMap, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "Card updated successfully: $cardId")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error updating card: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- GET CARD BY ID --------
    fun getCardById(
        cardId: String,
        onSuccess: (CardDetail?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .document(cardId)
            .get()
            .addOnSuccessListener { document ->
                val card = document.toObject(CardDetail::class.java)?.copy(cardId = document.id)
                onSuccess(card)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching card: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- GET CARDS FOR BOARD --------
    fun getCardsForBoard(
        boardId: String,
        onSuccess: (List<CardDetail>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .whereEqualTo("boardId", boardId)
            .get()
            .addOnSuccessListener { snapshot ->
                val cards = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CardDetail::class.java)?.copy(cardId = doc.id)
                }
                onSuccess(cards)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching cards for board: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- GET CARDS FOR TASK LIST --------
    fun getCardsForTaskList(
        taskListId: String,
        onSuccess: (List<CardDetail>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .whereEqualTo("taskListId", taskListId)
            .get()
            .addOnSuccessListener { snapshot ->
                val cards = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CardDetail::class.java)?.copy(cardId = doc.id)
                }
                onSuccess(cards)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching cards for task list: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- DELETE CARD --------
    fun deleteCard(
        cardId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .document(cardId)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error deleting card: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- DELETE ALL CARDS FOR TASK LIST --------
    fun deleteCardsForTaskList(
        taskListId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .whereEqualTo("taskListId", taskListId)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    onSuccess()
                    return@addOnSuccessListener
                }

                val batch = db.batch()
                snapshot.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Error deleting cards batch: ${e.message}", e)
                        onFailure(e)
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching cards for delete: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- DELETE ALL CARDS FOR BOARD --------
    fun deleteCardsForBoard(
        boardId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .whereEqualTo("boardId", boardId)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    onSuccess()
                    return@addOnSuccessListener
                }

                val batch = db.batch()
                snapshot.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Error deleting board cards batch: ${e.message}", e)
                        onFailure(e)
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching board cards to delete: ${e.message}", e)
                onFailure(e)
            }
    }

    // -------- LISTENER: TASK LIST --------
    fun listenToCardsForTaskList(
        taskListId: String,
        onCardsChanged: (List<CardDetail>) -> Unit,
        onFailure: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection(collectionName)
            .whereEqualTo("taskListId", taskListId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error)
                    return@addSnapshotListener
                }

                val cards = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CardDetail::class.java)?.copy(cardId = doc.id)
                } ?: emptyList()

                onCardsChanged(cards)
            }
    }

    // -------- LISTENER: BOARD --------
    fun listenToCardsForBoard(
        boardId: String,
        onCardsChanged: (List<CardDetail>) -> Unit,
        onFailure: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection(collectionName)
            .whereEqualTo("boardId", boardId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error)
                    return@addSnapshotListener
                }

                val cards = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CardDetail::class.java)?.copy(cardId = doc.id)
                } ?: emptyList()

                onCardsChanged(cards)
            }
    }

    // ✅ GET CARDS ASSIGNED TO USER (with comprehensive debug logging)
    fun getCardsAssignedToUser(
        email: String,
        onSuccess: (List<CardDetail>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (email.isBlank()) {
            Log.w(TAG, "⚠️ Email is blank, returning empty list")
            onSuccess(emptyList())
            return
        }

        Log.d(TAG, "=================================================")
        Log.d(TAG, "🔍 QUERYING CARDS ASSIGNED TO: $email")
        Log.d(TAG, "=================================================")

        db.collection(collectionName)
            .whereArrayContains("assignedTo", email)
            .get()
            .addOnSuccessListener { snapshot ->
                Log.d(TAG, "✅ Firestore returned ${snapshot.documents.size} documents")

                // Debug each raw document
                snapshot.documents.forEachIndexed { index, doc ->
                    Log.d(TAG, "---")
                    Log.d(TAG, "📄 Document #${index + 1}: ${doc.id}")
                    Log.d(TAG, "   Raw data: ${doc.data}")
                    Log.d(TAG, "   cardTitle: '${doc.getString("cardTitle")}'")
                    Log.d(TAG, "   boardId: '${doc.getString("boardId")}' (empty? ${doc.getString("boardId")?.isEmpty()})")
                    Log.d(TAG, "   taskListId: '${doc.getString("taskListId")}' (empty? ${doc.getString("taskListId")?.isEmpty()})")
                    Log.d(TAG, "   createdBy: '${doc.getString("createdBy")}'")
                    Log.d(TAG, "   assignedTo: ${doc.get("assignedTo")}")
                }

                // Map to CardDetail objects
                val cards = snapshot.documents.mapNotNull { doc ->
                    try {
                        val card = doc.toObject(CardDetail::class.java)
                        if (card == null) {
                            Log.e(TAG, "❌ Failed to deserialize document ${doc.id}")
                            null
                        } else {
                            val cardWithId = card.copy(cardId = doc.id)
                            Log.d(TAG, "✅ Mapped: ${cardWithId.cardTitle}")
                            Log.d(TAG, "   cardId: ${cardWithId.cardId}")
                            Log.d(TAG, "   boardId: '${cardWithId.boardId}' (empty? ${cardWithId.boardId.isEmpty()})")
                            Log.d(TAG, "   taskListId: '${cardWithId.taskListId}' (empty? ${cardWithId.taskListId.isEmpty()})")
                            Log.d(TAG, "   createdBy: ${cardWithId.createdBy}")
                            cardWithId
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "❌ Exception mapping document ${doc.id}: ${e.message}", e)
                        null
                    }
                }

                Log.d(TAG, "=================================================")
                Log.d(TAG, "🎯 FINAL RESULT: ${cards.size} cards successfully mapped")
                cards.forEach { card ->
                    Log.d(TAG, "   ✓ ${card.cardTitle} (board=${card.boardId}, list=${card.taskListId})")
                }
                Log.d(TAG, "=================================================")

                onSuccess(cards)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "❌ Firestore query FAILED: ${e.message}", e)
                onFailure(e)
            }
    }
}