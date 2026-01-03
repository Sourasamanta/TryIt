package com.example.tryit.Screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.tryit.R
import com.example.tryit.navigation.Screen
import com.example.tryit.viewmodel.UserInfoViewModel
import com.example.tryit.storage.FirebaseStorageManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch

@Composable
fun UserInfoScreen(
    navController: NavController,
    viewModel: UserInfoViewModel
) {
    val userInfo by viewModel.userInfo.collectAsState()

    var name by remember(userInfo.name) { mutableStateOf(userInfo.name) }
    var email by remember(userInfo.email) { mutableStateOf(userInfo.email) }
    var mobile by remember(userInfo.mobile) {
        mutableStateOf(if (userInfo.mobile != 0L) userInfo.mobile.toString() else "")
    }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            imageUri = uri
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "User Information",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colorResource(id = R.color.blue_primary)
        )

        Text(
            text = "Please enter your details",
            color = colorResource(id = R.color.dark_gray)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Profile Image Picker
        Box(
            modifier = Modifier
                .size(120.dp)
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .background(colorResource(id = R.color.teal_primary))
                .clickable(enabled = !isSaving) { imagePickerLauncher.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            when {
                imageUri != null -> {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Profile Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                userInfo.image.isNotEmpty() -> {
                    AsyncImage(
                        model = userInfo.image,
                        contentDescription = "Profile Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Text(
                        text = "Add\nPhoto",
                        color = colorResource(id = R.color.white),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Optional inline error
        if (errorText != null) {
            Text(
                text = errorText!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(name, { name = it }, "Name", enabled = !isSaving)
                AppTextField(email, { /* email disabled */ }, "Email", enabled = false)
                AppTextField(mobile, { mobile = it }, "Mobile Number", enabled = !isSaving)

                Button(
                    onClick = {
                        errorText = null

                        if (name.isBlank() || email.isBlank() || mobile.isBlank()) {
                            Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val mobileLong = mobile.toLongOrNull()
                        if (mobileLong == null) {
                            Toast.makeText(context, "Enter valid mobile number", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val uid = userInfo.id
                        if (uid.isBlank()) {
                            Toast.makeText(context, "User ID missing. Please sign in again.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        coroutineScope.launch {
                            isSaving = true
                            try {
                                // Upload image (only if user picked a new one)
                                val imageUrl = if (imageUri != null) {
                                    FirebaseStorageManager.uploadProfileImage(
                                        imageUri = imageUri!!,
                                        userId = uid
                                    )
                                } else userInfo.image

                                // Update ViewModel
                                viewModel.updateName(name)
                                viewModel.updateEmail(email)
                                viewModel.updateMobile(mobileLong)
                                viewModel.updateImage(imageUrl)

                                // Save to Firestore (await)
                                saveUserToFirestore(
                                    uid = uid,
                                    name = name,
                                    email = email,
                                    imageUrl = imageUrl,
                                    mobile = mobileLong
                                )

                                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()

                                // Navigate immediately and clear UserInfo from backstack
                                navController.navigate(Screen.FirstScreen.route) {
                                    popUpTo(Screen.UserInfoScreen.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } catch (e: Exception) {
                                errorText = e.message ?: "Failed to submit data"
                                Toast.makeText(context, "Failed to submit data", Toast.LENGTH_SHORT).show()
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(id = R.color.teal_primary),
                        contentColor = colorResource(id = R.color.white)
                    )
                ) {
                    if (isSaving) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorResource(id = R.color.white)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Saving...", fontSize = 16.sp)
                        }
                    } else {
                        Text("Submit", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

private suspend fun saveUserToFirestore(
    uid: String,
    name: String,
    email: String,
    imageUrl: String,
    mobile: Long
) {
    val db = FirebaseFirestore.getInstance()
    val data = hashMapOf(
        "id" to uid,
        "name" to name,
        "email" to email,
        "image" to imageUrl,
        "mobile" to mobile
    )

    // .set() with await ensures you *know* when it finished (or failed)
    db.collection("UserDb")
        .document(uid)
        .set(data)
        .await()
}

@Composable
private fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean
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
            focusedContainerColor = colorResource(id = R.color.white),
            unfocusedContainerColor = colorResource(id = R.color.white),
            cursorColor = colorResource(id = R.color.blue_primary),
            focusedIndicatorColor = colorResource(id = R.color.blue_primary),
            unfocusedIndicatorColor = colorResource(id = R.color.dark_gray)
        )
    )
}
