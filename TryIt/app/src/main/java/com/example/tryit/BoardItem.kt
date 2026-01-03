package com.example.tryit

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardDefaults.cardElevation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.tryit.data.BoardData
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun BoardItem(board: BoardData, navController: NavController) {
    val db = remember { FirebaseFirestore.getInstance() }

    // Simple cache for UID -> Name (lives as long as this composable instance)
    val nameCache = remember { mutableStateMapOf<String, String>() }

    val createdByUid = board.createdBy.trim()

    var createdByName by remember(createdByUid) {
        mutableStateOf(nameCache[createdByUid] ?: "")
    }

    LaunchedEffect(createdByUid) {
        if (createdByUid.isBlank()) {
            createdByName = "Unknown"
            return@LaunchedEffect
        }

        // Use cache if present
        nameCache[createdByUid]?.let { cached ->
            createdByName = cached
            return@LaunchedEffect
        }

        // Fetch from UserDb/{uid}
        db.collection("UserDb")
            .document(createdByUid)
            .get()
            .addOnSuccessListener { doc ->
                val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "Unknown"
                nameCache[createdByUid] = name
                createdByName = name

                Log.d("BoardItem", "Resolved createdBy UID=$createdByUid -> name=$name")
            }
            .addOnFailureListener { e ->
                createdByName = "Unknown"
                Log.e("BoardItem", "Failed to resolve user name for UID=$createdByUid: ${e.message}", e)
            }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { navController.navigate("tasks/${board.id}") },
        shape = RoundedCornerShape(12.dp),
        elevation = cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Board Image
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colorResource(id = R.color.teal_primary)),
                contentAlignment = Alignment.Center
            ) {
                if (board.image.isNotEmpty()) {
                    AsyncImage(
                        model = board.image,
                        contentDescription = "Board Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = board.name.take(1).uppercase(),
                        color = colorResource(id = R.color.white),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Log.d("BoardItem", "Board: ${board.name}, createdBy UID: ${board.createdBy}")

                Text(
                    text = board.name.ifEmpty { "Untitled Board" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                // ✅ Show name, not UID
                Text(
                    text = if (createdByName.isNotBlank()) createdByName else "Loading...",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraLight
                )
            }
        }
    }
}
