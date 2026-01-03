package com.example.tryit.FireStore

import android.util.Log
import com.example.tryit.data.TaskCardDto
import com.example.tryit.data.TaskListDto
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore

class TaskFirestoreManager {

    private val TAG = "TaskFirestore"
    private val db: FirebaseFirestore = Firebase.firestore
    private val collectionName = "TaskLists"

    // -------- CREATE TASK LIST --------
    fun createTaskList(
        taskList: TaskListDto,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .add(taskList)
            .addOnSuccessListener {
                Log.d(TAG, "TaskList created: ${it.id}")
                onSuccess(it.id)
            }
            .addOnFailureListener {
                Log.e(TAG, "Error creating task list: ${it.message}", it)
                onFailure(it)
            }
    }

    // -------- GET TASK LISTS FOR BOARD --------
    fun getTaskListsForBoard(
        boardId: String,
        onSuccess: (List<TaskListDto>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .whereEqualTo("boardId", boardId)
            .get()
            .addOnSuccessListener { snapshot ->
                val lists = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(TaskListDto::class.java)?.copy(id = doc.id)
                }
                onSuccess(lists)
            }
            .addOnFailureListener {
                Log.e(TAG, "Error fetching task lists: ${it.message}", it)
                onFailure(it)
            }
    }

    // ✅ NEW: GET TASK LIST BY ID (needed by AssignedWorkViewModel)
    fun getTaskListById(
        taskListId: String,
        onSuccess: (TaskListDto?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (taskListId.isBlank()) {
            onSuccess(null)
            return
        }

        db.collection(collectionName)
            .document(taskListId)
            .get()
            .addOnSuccessListener { doc ->
                val list = doc.toObject(TaskListDto::class.java)?.copy(id = doc.id)
                onSuccess(list)
            }
            .addOnFailureListener {
                Log.e(TAG, "Error fetching task list by id: ${it.message}", it)
                onFailure(it)
            }
    }

    // -------- UPDATE TASK LIST --------
    fun updateTaskList(
        taskListId: String,
        updates: Map<String, Any>,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .document(taskListId)
            .update(updates)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener {
                Log.e(TAG, "Error updating task list: ${it.message}", it)
                onFailure(it)
            }
    }

    // -------- DELETE TASK LIST --------
    fun deleteTaskList(
        taskListId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection(collectionName)
            .document(taskListId)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener {
                Log.e(TAG, "Error deleting task list: ${it.message}", it)
                onFailure(it)
            }
    }

    // -------- DELETE ALL TASK LISTS FOR A BOARD --------
    fun deleteTaskListsForBoard(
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
                    .addOnFailureListener {
                        Log.e(TAG, "Error deleting task lists batch: ${it.message}", it)
                        onFailure(it)
                    }
            }
            .addOnFailureListener {
                Log.e(TAG, "Error fetching task lists to delete: ${it.message}", it)
                onFailure(it)
            }
    }

    // -------- ADD CARD REFERENCE TO TASK LIST --------
    fun addCard(
        taskListId: String,
        updatedCards: List<TaskCardDto>,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        updateTaskList(taskListId, mapOf("cards" to updatedCards), onSuccess, onFailure)
    }

    // -------- DELETE CARD REFERENCE FROM TASK LIST --------
    fun deleteCard(
        taskListId: String,
        updatedCards: List<TaskCardDto>,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        updateTaskList(taskListId, mapOf("cards" to updatedCards), onSuccess, onFailure)
    }
}
