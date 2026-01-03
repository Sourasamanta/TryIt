package com.example.tryit.FireStore

import android.util.Log
import com.example.tryit.viewmodel.UserInfoViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await

// Data class for your entity
data class MyData(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val image: String = "",
    val mobile: Long = 0,
)

class FirestoreManager {
    private val TAG = "Authenticate"
    private val db: FirebaseFirestore = Firebase.firestore
    private val collectionName = "UserDb"

    // Add new data using id as primary key
    fun addData(
        id: String,
        name: String,
        email: String,
        image: String,
        mobile: Long,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        try {
            val data = MyData(
                id = id,
                name = name,
                email = email,
                image = image,
                mobile = mobile,
            )

            db.collection(collectionName)
                .document(id)
                .set(data)
                .addOnSuccessListener {
                    Log.d(TAG, "Data added with ID: $id")
                    onSuccess()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error adding data: ${e.message}", e)
                    onFailure(e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in addData: ${e.message}", e)
            onFailure(e)
        }
    }

    // Retrieve data by id with ViewModel
    fun getDataById(id: String, viewModel: UserInfoViewModel) {
        try {
            Log.d(TAG, "Fetching data for ID: $id")
            db.collection(collectionName)
                .document(id)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        document.toObject(MyData::class.java)?.let { data ->
                            Log.d(TAG, "Data retrieved: name=${data.name}, email=${data.email}")
                            viewModel.updateName(data.name)
                            viewModel.updateEmail(data.email)
                            viewModel.updateMobile(data.mobile)
                            viewModel.updateImage(data.image)
                            viewModel.updateId(data.id)
                            Log.i(TAG, "ViewModel updated successfully")
                        } ?: run {
                            Log.w(TAG, "Document exists but couldn't convert to MyData")
                        }
                    } else {
                        Log.w(TAG, "Document does not exist for ID: $id")
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error fetching data: ${e.message}", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in getDataById: ${e.message}", e)
        }
    }

    // Retrieve data by id with callbacks
    fun getDataById(id: String, onSuccess: (MyData) -> Unit, onFailure: (Exception) -> Unit) {
        try {
            Log.d(TAG, "Fetching data for ID: $id")
            db.collection(collectionName)
                .document(id)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        document.toObject(MyData::class.java)?.let { data ->
                            Log.i(TAG, "Data retrieved successfully")
                            onSuccess(data)
                        } ?: run {
                            Log.w(TAG, "Document exists but couldn't convert to MyData")
                            onFailure(Exception("Failed to parse document"))
                        }
                    } else {
                        Log.w(TAG, "Document does not exist for ID: $id")
                        onFailure(Exception("Document not found"))
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error fetching data: ${e.message}", e)
                    onFailure(e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in getDataById: ${e.message}", e)
            onFailure(e)
        }
    }

    // -------- CHECK IF EMAIL EXISTS IN USERDB --------
    fun checkEmailExists(email: String, onSuccess: (Boolean, String?) -> Unit, onFailure: (Exception) -> Unit) {
        try {
            Log.d(TAG, "Checking if email exists: $email")
            db.collection(collectionName)
                .whereEqualTo("email", email)
                .get()
                .addOnSuccessListener { result ->
                    if (!result.isEmpty) {
                        val userId = result.documents[0].id
                        Log.d(TAG, "Email found with user ID: $userId")
                        onSuccess(true, userId)
                    } else {
                        Log.d(TAG, "Email not found: $email")
                        onSuccess(false, null)
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error checking email: ${e.message}", e)
                    onFailure(e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in checkEmailExists: ${e.message}", e)
            onFailure(e)
        }
    }

    // -------- VALIDATE MULTIPLE EMAILS (IMPROVED) --------
    suspend fun validateEmailsAsync(emails: List<String>): Pair<Map<String, String>, List<String>> {
        val emailToUserId = mutableMapOf<String, String>()
        val invalidEmails = mutableListOf<String>()

        if (emails.isEmpty()) {
            return Pair(emailToUserId, invalidEmails)
        }

        try {
            for (email in emails) {
                try {
                    val result = db.collection(collectionName)
                        .whereEqualTo("email", email)
                        .get()
                        .await()

                    if (!result.isEmpty) {
                        val userId = result.documents[0].id
                        emailToUserId[email] = userId
                        Log.d(TAG, "Email validated: $email -> $userId")
                    } else {
                        invalidEmails.add(email)
                        Log.d(TAG, "Email not found: $email")
                    }
                } catch (e: Exception) {
                    invalidEmails.add(email)
                    Log.e(TAG, "Error validating email $email: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in validateEmailsAsync: ${e.message}", e)
            return Pair(emptyMap(), emails)
        }

        return Pair(emailToUserId, invalidEmails)
    }

    // -------- VALIDATE MULTIPLE EMAILS (CALLBACK VERSION) --------
    fun validateEmails(
        emails: List<String>,
        onSuccess: (Map<String, String>) -> Unit,
        onFailure: (List<String>) -> Unit
    ) {
        try {
            val emailToUserId = mutableMapOf<String, String>()
            val invalidEmails = mutableListOf<String>()
            var processedCount = 0

            if (emails.isEmpty()) {
                onSuccess(emailToUserId)
                return
            }

            emails.forEach { email ->
                checkEmailExists(
                    email = email,
                    onSuccess = { exists, userId ->
                        synchronized(this) {
                            processedCount++
                            if (exists && userId != null) {
                                emailToUserId[email] = userId
                            } else {
                                invalidEmails.add(email)
                            }

                            // Check if all emails have been processed
                            if (processedCount == emails.size) {
                                if (invalidEmails.isEmpty()) {
                                    onSuccess(emailToUserId)
                                } else {
                                    onFailure(invalidEmails)
                                }
                            }
                        }
                    },
                    onFailure = { exception ->
                        synchronized(this) {
                            processedCount++
                            invalidEmails.add(email)
                            Log.e(TAG, "Error validating email $email: ${exception.message}")

                            if (processedCount == emails.size) {
                                onFailure(invalidEmails)
                            }
                        }
                    }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in validateEmails: ${e.message}", e)
            onFailure(emails)
        }
    }

    // Update data by id
    fun updateData(
        id: String,
        name: String,
        email: String,
        image: String,
        mobile: Long,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        try {
            val updates = hashMapOf<String, Any>(
                "name" to name,
                "email" to email,
                "image" to image,
                "mobile" to mobile
            )

            db.collection(collectionName)
                .document(id)
                .update(updates)
                .addOnSuccessListener {
                    Log.d(TAG, "Data updated successfully")
                    onSuccess()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error updating data: ${e.message}", e)
                    onFailure(e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in updateData: ${e.message}", e)
            onFailure(e)
        }
    }

    // Delete data by id
    fun deleteData(id: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        try {
            db.collection(collectionName)
                .document(id)
                .delete()
                .addOnSuccessListener {
                    Log.d(TAG, "Data deleted successfully")
                    onSuccess()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error deleting data: ${e.message}", e)
                    onFailure(e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in deleteData: ${e.message}", e)
            onFailure(e)
        }
    }

    // Get all data (optional)
    fun getAllData(onSuccess: (List<MyData>) -> Unit, onFailure: (Exception) -> Unit) {
        try {
            db.collection(collectionName)
                .get()
                .addOnSuccessListener { result ->
                    val dataList = result.mapNotNull { document ->
                        document.toObject(MyData::class.java)
                    }
                    Log.d(TAG, "Retrieved ${dataList.size} items")
                    onSuccess(dataList)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error getting all data: ${e.message}", e)
                    onFailure(e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in getAllData: ${e.message}", e)
            onFailure(e)
        }
    }

    fun getUserNameById(
        uid: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        db.collection(collectionName)
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val name = doc.getString("name") ?: "Unknown"
                onSuccess(name)
            }
            .addOnFailureListener { e ->
                onFailure(e)
            }
    }

}