package com.example.tryit.storage

import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import kotlinx.coroutines.tasks.await
import java.util.UUID

object FirebaseStorageManager {

    private val storage: FirebaseStorage = Firebase.storage

    /**
     * Upload profile image to Firebase Storage and return download URL
     */
    suspend fun uploadProfileImage(
        imageUri: Uri,
        userId: String
    ): String {
        // Storage path: profile_images/{userId}/{random}.jpg
        val fileName = UUID.randomUUID().toString() + ".jpg"
        val imageRef = storage.reference
            .child("profile_images")
            .child(userId)
            .child(fileName)

        // Upload image
        imageRef.putFile(imageUri).await()

        // Get download URL
        return imageRef.downloadUrl.await().toString()
    }

    /**
     * Upload board image to Firebase Storage and return download URL
     */
    suspend fun uploadBoardImage(
        imageUri: Uri,
        boardName: String
    ): String {
        // Storage path: board_images/{sanitized_board_name}_{timestamp}.jpg
        val timestamp = System.currentTimeMillis()
        val sanitizedName = boardName.replace(Regex("[^a-zA-Z0-9]"), "_")
        val fileName = "${sanitizedName}_${timestamp}.jpg"

        val imageRef = storage.reference
            .child("board_images")
            .child(fileName)

        // Upload image
        imageRef.putFile(imageUri).await()

        // Get download URL (this is what persists across restarts)
        return imageRef.downloadUrl.await().toString()
    }

    /**
     * Delete image from Firebase Storage
     */
    suspend fun deleteImage(imageUrl: String) {
        try {
            val imageRef = storage.getReferenceFromUrl(imageUrl)
            imageRef.delete().await()
        } catch (e: Exception) {
            // Image might not exist or URL is invalid
            e.printStackTrace()
        }
    }
}