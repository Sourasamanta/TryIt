package com.example.tryit.Screens

import com.example.tryit.viewmodel.BoardViewModel
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.tryit.viewmodel.UserInfoViewModel
import com.example.tryit.R
import com.example.tryit.storage.FirebaseStorageManager
import com.example.tryit.ui.theme.MainFont
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BoardScreen(
    navController: NavController,
    boardViewModel: BoardViewModel,
    userViewModel: UserInfoViewModel
) {
    var boardName by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var isUploading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentUser = userViewModel.userInfo.value
    val errorMessage by boardViewModel.errorMessage

    // Show error messages
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            boardViewModel.clearError()
        }
    }

    val imagePickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            imageUri = uri
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Create Board", fontFamily = MainFont) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = colorResource(id = R.color.white)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorResource(id = R.color.red_accent),
                    titleContentColor = colorResource(id = R.color.white)
                )
            )
        },
        content = { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Board Image Picker
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(colorResource(id = R.color.orange_accent))
                        .clickable {
                            if (!isUploading) {
                                imagePickerLauncher.launch("image/*")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isUploading -> {
                            CircularProgressIndicator(
                                color = colorResource(id = R.color.white),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        imageUri != null -> {
                            AsyncImage(
                                model = imageUri,
                                contentDescription = "Board Image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Text(
                                text = "Add\nPhoto",
                                color = colorResource(id = R.color.dark_gray),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Board Name TextField
                AppTextField(
                    value = boardName,
                    onValueChange = { boardName = it },
                    label = "Board Name",
                    enabled = !isUploading
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Create Button
                Button(
                    onClick = {
                        if (boardName.isBlank()) {
                            Toast.makeText(context, "Please enter a board name", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        if (currentUser.id.isEmpty()) {
                            Toast.makeText(context, "User not found. Please sign in again.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isUploading = true

                        scope.launch {
                            try {
                                // Upload image to Firebase Storage if present
                                val imageUrl = if (imageUri != null) {
                                    FirebaseStorageManager.uploadBoardImage(
                                        imageUri = imageUri!!,
                                        boardName = boardName
                                    )
                                } else {
                                    "" // No image
                                }

                                // ✅ FIXED: Pass userId instead of name
                                boardViewModel.updateName(boardName)
                                boardViewModel.updateImage(imageUrl)
                                boardViewModel.updateCreatedBy(currentUser.id) // ✅ Now passing user ID
                                boardViewModel.updateAssignedTo(currentUser.id)

                                // Save board to Firestore
                                boardViewModel.saveBoard(
                                    onSuccess = {
                                        isUploading = false
                                        Log.d("BoardScreen", "Board created successfully")
                                        Toast.makeText(context, "Board created!", Toast.LENGTH_SHORT).show()
                                        navController.popBackStack()
                                    },
                                    onFailure = { exception ->
                                        isUploading = false
                                        Log.e("BoardScreen", "Failed to create board: ${exception.message}")
                                        Toast.makeText(
                                            context,
                                            "Failed to create board: ${exception.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                            } catch (e: Exception) {
                                isUploading = false
                                Log.e("BoardScreen", "Failed to upload image: ${e.message}")
                                Toast.makeText(
                                    context,
                                    "Failed to upload image: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = !isUploading && boardName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(id = R.color.red_accent),
                        contentColor = colorResource(id = R.color.white)
                    )
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            color = colorResource(id = R.color.white),
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(text = "Create", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    )
}

@Composable
private fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean = true
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = TextFieldDefaults.colors(
            focusedTextColor = colorResource(id = R.color.black),
            unfocusedTextColor = colorResource(id = R.color.black),
            disabledTextColor = colorResource(id = R.color.dark_gray),
            focusedContainerColor = colorResource(id = R.color.white),
            unfocusedContainerColor = colorResource(id = R.color.white),
            disabledContainerColor = colorResource(id = R.color.white),
            cursorColor = colorResource(id = R.color.blue_primary),
            focusedIndicatorColor = colorResource(id = R.color.blue_primary),
            unfocusedIndicatorColor = colorResource(id = R.color.dark_gray)
        )
    )
}