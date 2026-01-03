package com.example.tryit.Screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import com.example.tryit.R
import com.example.tryit.navigation.Screen
import com.example.tryit.viewmodel.CardDetail
import com.example.tryit.viewmodel.CardViewModel
import com.example.tryit.viewmodel.TaskViewModel
import com.github.skydoves.colorpicker.compose.*
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID

private const val TAG = "AddTaskScreen"

data class TaskList(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val color: Color,
    val cards: List<TaskCard> = listOf()
)

data class TaskCard(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val color: Color = Color.White // Default to white, will update from Firestore
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskScreen(
    navController: NavController,
    viewModel: TaskViewModel,
    boardId: String,
    cardViewModel: CardViewModel
) {
    val taskLists by viewModel.taskLists
    val errorMessage by viewModel.errorMessage
    var showAddListDialog by remember { mutableStateOf(false) }
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val context = LocalContext.current

    // Load task lists and listen for real-time updates
    LaunchedEffect(boardId) {
        // Load task lists (this will also load card colors internally)
        viewModel.loadTaskLists(boardId)

        // Start listening to card changes for real-time color updates
        cardViewModel.startListeningToCardsForBoard(boardId) { updatedCards ->
            viewModel.updateCardsFromFirestore(updatedCards)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cardViewModel.stopListeningToCards()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Add Task",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.white)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            "Back",
                            tint = colorResource(id = R.color.white)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAddListDialog = true }) {
                        Icon(
                            Icons.Default.AddCircleOutline,
                            "Add",
                            tint = colorResource(id = R.color.white)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorResource(id = R.color.yellow_accent)
                )
            )
        }
    ) { paddingValues ->
        LazyRow(
            contentPadding = paddingValues,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            items(taskLists, key = { it.id }) { taskList ->
                CardList(
                    taskList = taskList,
                    boardId = boardId,
                    currentUserId = currentUserId,
                    onDeleteList = { viewModel.deleteTaskList(taskList.id) },
                    onAddCard = { firestoreCardId, cardTitle, cardColor ->
                        viewModel.addCard(taskList.id, firestoreCardId, cardTitle, cardColor)
                    },
                    onDeleteCard = { cardId ->
                        viewModel.deleteCard(taskList.id, cardId)
                    },
                    onEditList = { newName, newColor ->
                        viewModel.updateTaskList(
                            taskList.copy(name = newName, color = newColor)
                        )
                    },
                    navcontroller = navController,
                    cardViewModel = cardViewModel
                )
            }

            item {
                AddListButton(onClick = { showAddListDialog = true })
            }
        }

        if (showAddListDialog) {
            AddListDialog(
                onDismiss = { showAddListDialog = false },
                onConfirm = { listName, listColor ->
                    viewModel.addTaskList(
                        TaskList(name = listName, color = listColor),
                        boardId = boardId
                    )
                    showAddListDialog = false
                }
            )
        }
    }
}

@Composable
fun CardList(
    taskList: TaskList,
    boardId: String,
    currentUserId: String,
    onDeleteList: () -> Unit,
    onAddCard: (String, String, Color) -> Unit,
    onDeleteCard: (String) -> Unit,
    onEditList: (String, Color) -> Unit,
    navcontroller: NavController,
    cardViewModel: CardViewModel
) {
    var showAddCardDialog by remember { mutableStateOf(false) }
    var showEditListDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val cardHeight = 80.dp
    val headerHeight = 60.dp
    val buttonHeight = 50.dp
    val padding = 32.dp
    val minHeight = 300.dp

    val calculatedHeight = headerHeight + buttonHeight + padding + (cardHeight * taskList.cards.size)
    val finalHeight = if (calculatedHeight > minHeight) calculatedHeight else minHeight

    Card(
        modifier = Modifier
            .width(300.dp)
            .height(finalHeight),
        colors = CardDefaults.cardColors(containerColor = taskList.color),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    taskList.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = taskList.color.complementary()
                )

                Row {
                    IconButton(onClick = { showEditListDialog = true }) {
                        Icon(Icons.Default.Create, "Edit", tint = taskList.color.complementary())
                    }
                    IconButton(onClick = onDeleteList) {
                        Icon(Icons.Default.Delete, "Delete", tint = taskList.color.complementary())
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                taskList.cards.forEach { card ->
                    TaskCardItem(
                        card = card,
                        listBackgroundColor = taskList.color,
                        boardId = boardId,
                        taskListId = taskList.id,
                        createdBy = currentUserId,
                        onDelete = { onDeleteCard(card.id) },
                        navcontroller = navcontroller,
                        cardViewModel = cardViewModel
                    )
                }

                Button(
                    onClick = { showAddCardDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = taskList.color.complementary().copy(alpha = 0.2f)
                    )
                ) {
                    Icon(Icons.Default.Add, "Add Card", tint = taskList.color.complementary())
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Card", color = taskList.color.complementary())
                }
            }
        }
    }

    if (showAddCardDialog) {
        AddCardDialog(
            onDismiss = { showAddCardDialog = false },
            onConfirm = { cardTitle ->
                val newCard = CardDetail.create(
                    cardId = "",
                    cardTitle = cardTitle,
                    description = "",
                    assignedTo = emptyList(),
                    selectedDate = "",
                    listColor = Color.White, // Start with white, will update via listener
                    boardId = boardId,
                    taskListId = taskList.id,
                    createdBy = currentUserId
                )

                cardViewModel.createCard(
                    cardDetail = newCard,
                    onSuccess = { firestoreCardId ->
                        onAddCard(firestoreCardId, cardTitle, Color.White) // Add with white initially
                        showAddCardDialog = false
                        Toast.makeText(context, "Card created!", Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { exception ->
                        Toast.makeText(
                            context,
                            "Failed: ${exception.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                        showAddCardDialog = false
                    }
                )
            }
        )
    }

    if (showEditListDialog) {
        EditListDialog(
            currentName = taskList.name,
            currentColor = taskList.color,
            onDismiss = { showEditListDialog = false },
            onConfirm = { newName, newColor ->
                onEditList(newName, newColor)
                showEditListDialog = false
            }
        )
    }
}

@Composable
fun TaskCardItem(
    card: TaskCard,
    listBackgroundColor: Color,
    boardId: String,
    taskListId: String,
    createdBy: String,
    onDelete: () -> Unit,
    navcontroller: NavController,
    cardViewModel: CardViewModel
) {
    // Use the card's color (from Firestore)
    val cardColor = card.color
    val hasCustomColor = cardColor != Color.White

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clickable {
                Log.d(TAG, "Opening card ${card.id} with color: ${cardColor}")
                cardViewModel.setCardDetail(
                    cardId = card.id,
                    cardTitle = card.title,
                    listColor = cardColor,
                    boardId = boardId,
                    taskListId = taskListId,
                    createdBy = createdBy
                )
                navcontroller.navigate("${Screen.CardDetailScreen.route}/${card.id}")
            },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left color stripe - only show if custom color is set
            if (hasCustomColor) {
                Surface(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight(),
                    color = cardColor,
                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                ) {}
            }

            // Content
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        start = if (hasCustomColor) 12.dp else 16.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    card.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        "Delete Card",
                        tint = Color.Red,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AddListButton(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(300.dp)
            .height(300.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white)),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IconButton(onClick = onClick) {
                Icon(Icons.Default.Add, "Add List", tint = colorResource(id = R.color.blue_primary))
            }
            Text("Add List", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AddListDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Color) -> Unit
) {
    var listName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(Color(0xFF6200EE)) }
    var showColorPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Add New List", fontSize = 20.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = listName,
                    onValueChange = { listName = it },
                    label = { Text("List Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("List Color:")
                    Button(
                        onClick = { showColorPicker = !showColorPicker },
                        colors = ButtonDefaults.buttonColors(containerColor = selectedColor)
                    ) {
                        Text("Pick Color", color = selectedColor.complementary())
                    }
                }

                if (showColorPicker) {
                    ColorPickerSection(
                        initialColor = selectedColor,
                        onColorSelected = { selectedColor = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (listName.isNotBlank()) {
                                onConfirm(listName, selectedColor)
                            }
                        },
                        enabled = listName.isNotBlank()
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}

@Composable
fun EditListDialog(
    currentName: String,
    currentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (String, Color) -> Unit
) {
    var listName by remember { mutableStateOf(currentName) }
    var selectedColor by remember { mutableStateOf(currentColor) }
    var showColorPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Edit List", fontSize = 20.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = listName,
                    onValueChange = { listName = it },
                    label = { Text("List Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("List Color:")
                    Button(
                        onClick = { showColorPicker = !showColorPicker },
                        colors = ButtonDefaults.buttonColors(containerColor = selectedColor)
                    ) {
                        Text("Pick Color", color = selectedColor.complementary())
                    }
                }

                if (showColorPicker) {
                    ColorPickerSection(
                        initialColor = selectedColor,
                        onColorSelected = { selectedColor = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (listName.isNotBlank()) {
                                onConfirm(listName, selectedColor)
                            }
                        },
                        enabled = listName.isNotBlank()
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun AddCardDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var cardTitle by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Add New Card", fontSize = 20.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = cardTitle,
                    onValueChange = { cardTitle = it },
                    label = { Text("Card Title") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (cardTitle.isNotBlank()) {
                                onConfirm(cardTitle)
                            }
                        },
                        enabled = cardTitle.isNotBlank()
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}