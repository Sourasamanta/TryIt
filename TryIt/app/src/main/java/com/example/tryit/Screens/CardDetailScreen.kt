package com.example.tryit.Screens

import android.app.DatePickerDialog
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import com.example.tryit.FireStore.FirestoreManager
import com.example.tryit.viewmodel.CardViewModel
import com.example.tryit.viewmodel.CardDetail
import com.example.tryit.viewmodel.toArgbLong
import com.github.skydoves.colorpicker.compose.*
import com.google.firebase.auth.FirebaseAuth
import java.util.*

private const val TAG = "CardDetailScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    navController: NavController,
    cardViewModel: CardViewModel,
    cardId: String
) {
    Log.d(TAG, "CardDetailScreen START cardId=$cardId")

    val context = LocalContext.current
    val firestoreManager = remember { FirestoreManager() }

    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val currentUserEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""

    // Local state
    var cardLoaded by remember { mutableStateOf(false) }
    var cardName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var emailList by remember { mutableStateOf<List<String>>(emptyList()) }
    var invalidEmails by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedDate by remember { mutableStateOf("") }
    var listColor by remember { mutableStateOf(Color(0xFF6200EE)) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var boardId by remember { mutableStateOf("") }
    var taskListId by remember { mutableStateOf("") }
    var createdBy by remember { mutableStateOf("") }

    // Permissions
    var isCreator by remember { mutableStateOf(false) }
    var isViewOnly by remember { mutableStateOf(true) }
    var hasPermission by remember { mutableStateOf(false) }

    val isLoading by cardViewModel.isLoading
    val errorMessage by cardViewModel.errorMessage

    // Load card
    LaunchedEffect(cardId) {
        if (cardId.isNotEmpty() && !cardLoaded) {
            cardViewModel.loadCardById(cardId)
        }
    }

    // Update state when card loads
    LaunchedEffect(cardViewModel.currentCard.value) {
        cardViewModel.currentCard.value?.let { card ->
            Log.d(TAG, "Card loaded, color ARGB: ${card.listColorArgb}")

            cardName = card.cardTitle
            description = card.description
            emailList = card.assignedTo
            selectedDate = card.selectedDate
            listColor = card.listColor // Use the helper property
            boardId = card.boardId
            taskListId = card.taskListId
            createdBy = card.createdBy

            isCreator = card.createdBy == currentUserId
            isViewOnly = !isCreator && card.assignedTo.contains(currentUserEmail)
            hasPermission = isCreator || card.assignedTo.contains(currentUserEmail)

            Log.d(TAG, "Permissions: creator=$isCreator viewOnly=$isViewOnly")

            if (!hasPermission) {
                Toast.makeText(context, "No permission", Toast.LENGTH_LONG).show()
                navController.popBackStack()
            }

            cardLoaded = true
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            cardViewModel.clearError()
        }
    }

    val calendar = Calendar.getInstance()
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Card Details", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (isCreator && cardLoaded) {
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(Icons.Default.Close, "Delete", tint = Color.Red)
                        }
                    }
                    if (isViewOnly && cardLoaded) {
                        Text(
                            "View Only",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .background(Color.LightGray.copy(0.3f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!cardLoaded && isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = listColor)
                }
            } else if (cardLoaded) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp)
                ) {
                    OutlinedTextField(
                        value = cardName,
                        onValueChange = { cardName = it },
                        label = { Text("Card Name") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading && !isViewOnly
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Description") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                enabled = !isLoading && !isViewOnly
                            )

                            // Email section
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = {
                                            emailInput = it
                                            if (invalidEmails.contains(it.trim())) {
                                                invalidEmails = invalidEmails - it.trim()
                                            }
                                        },
                                        label = { Text("Add Email") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        modifier = Modifier.weight(1f),
                                        enabled = !isLoading && !isViewOnly,
                                        isError = invalidEmails.contains(emailInput.trim())
                                    )

                                    IconButton(
                                        onClick = {
                                            val email = emailInput.trim()
                                            if (email.isNotEmpty() &&
                                                android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() &&
                                                !emailList.contains(email)) {
                                                firestoreManager.checkEmailExists(
                                                    email = email,
                                                    onSuccess = { exists, _ ->
                                                        if (exists) {
                                                            emailList = emailList + email
                                                            emailInput = ""
                                                        } else {
                                                            invalidEmails = invalidEmails + email
                                                            Toast.makeText(context, "Email not found", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    onFailure = {
                                                        Toast.makeText(context, "Error checking email", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        },
                                        enabled = !isLoading && !isViewOnly
                                    ) {
                                        Icon(Icons.Default.Add, "Add Email")
                                    }
                                }

                                if (emailList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(emailList) { email ->
                                            EmailChip(
                                                email = email,
                                                isInvalid = invalidEmails.contains(email),
                                                onRemove = {
                                                    if (!isViewOnly) {
                                                        emailList = emailList - email
                                                        invalidEmails = invalidEmails - email
                                                    }
                                                },
                                                enabled = !isViewOnly
                                            )
                                        }
                                    }
                                }
                            }

                            // Date picker
                            OutlinedTextField(
                                value = selectedDate,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Date") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isLoading && !isViewOnly) {
                                        if (!isViewOnly) {
                                            DatePickerDialog(
                                                context,
                                                { _, year, month, day ->
                                                    selectedDate = "$day/${month + 1}/$year"
                                                },
                                                calendar.get(Calendar.YEAR),
                                                calendar.get(Calendar.MONTH),
                                                calendar.get(Calendar.DAY_OF_MONTH)
                                            ).apply {
                                                datePicker.minDate = calendar.timeInMillis
                                            }.show()
                                        }
                                    },
                                enabled = false
                            )

                            // Color picker
                            if (!isViewOnly) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Card Color:")
                                    Button(
                                        onClick = { showColorPicker = !showColorPicker },
                                        colors = ButtonDefaults.buttonColors(containerColor = listColor),
                                        enabled = !isLoading
                                    ) {
                                        Text("Pick Color", color = listColor.complementary())
                                    }
                                }

                                if (showColorPicker) {
                                    ColorPickerSection(
                                        initialColor = listColor,
                                        onColorSelected = {
                                            listColor = it
                                            Log.d(TAG, "Color changed to ARGB: ${it.toArgbLong()}")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Update button
                    if (!isViewOnly) {
                        Button(
                            onClick = {
                                Log.d(TAG, "Saving card with color ARGB: ${listColor.toArgbLong()}")

                                val updatedCard = CardDetail.create(
                                    cardId = cardId,
                                    cardTitle = cardName,
                                    description = description,
                                    assignedTo = emailList,
                                    selectedDate = selectedDate,
                                    listColor = listColor,
                                    boardId = boardId,
                                    taskListId = taskListId,
                                    createdBy = createdBy
                                )

                                cardViewModel.updateCardDetail(
                                    cardDetail = updatedCard,
                                    onSuccess = {
                                        Toast.makeText(context, "Card updated!", Toast.LENGTH_SHORT).show()
                                        navController.navigateUp()
                                    },
                                    onFailure = { }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = listColor),
                            enabled = !isLoading && cardName.isNotBlank()
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = listColor.complementary()
                                )
                            } else {
                                Text("Update", fontSize = 16.sp, color = listColor.complementary())
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete dialog
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Card") },
            text = { Text("Are you sure? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        cardViewModel.deleteCard(
                            cardId = cardId,
                            onSuccess = {
                                Toast.makeText(context, "Card deleted", Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            }
                        )
                        showDeleteConfirmation = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun EmailChip(
    email: String,
    isInvalid: Boolean,
    onRemove: () -> Unit,
    enabled: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isInvalid) Color.Red.copy(0.2f) else MaterialTheme.colorScheme.primaryContainer,
        border = if (isInvalid) BorderStroke(1.dp, Color.Red) else null,
        modifier = Modifier.height(32.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                email,
                fontSize = 14.sp,
                color = if (isInvalid) Color.Red else MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (enabled) {
                Icon(
                    Icons.Default.Close,
                    "Remove",
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onRemove() },
                    tint = if (isInvalid) Color.Red else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun ColorPickerSection(
    initialColor: Color,
    onColorSelected: (Color) -> Unit
) {
    val controller = rememberColorPickerController()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HsvColorPicker(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            controller = controller,
            onColorChanged = { onColorSelected(it.color) }
        )

        BrightnessSlider(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            controller = controller
        )
    }
}

fun Color.complementary(): Color {
    return if ((red * 0.299 + green * 0.587 + blue * 0.114) > 0.5) Color.Black else Color.White
}