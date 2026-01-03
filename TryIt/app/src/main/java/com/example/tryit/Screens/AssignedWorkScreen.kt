package com.example.tryit.Screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardDefaults.cardElevation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.tryit.R
import com.example.tryit.navigation.Screen
import com.example.tryit.viewmodel.AssignedBoardUi
import com.example.tryit.viewmodel.AssignedCardUi
import com.example.tryit.viewmodel.AssignedTaskListUi
import com.example.tryit.viewmodel.AssignedWorkViewModel
import com.example.tryit.viewmodel.CardViewModel
import com.google.firebase.auth.FirebaseAuth

// ✅ Keep these imports (as you requested):
// import com.example.tryit.Screens.AssignedWorkScreen
// import com.example.tryit.Screens.AssignedBoardDetailScreen
// import com.example.tryit.Screens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignedWorkScreen(
    navController: NavController,
    assignedWorkViewModel: AssignedWorkViewModel,
    cardViewModel: CardViewModel
) {
    val userEmail = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    val allBoards by assignedWorkViewModel.assignedBoards
    val isLoading by assignedWorkViewModel.isLoading
    val error by assignedWorkViewModel.errorMessage

    // ✅ createdBy is UID, so compare only with currentUserId (not email)
    val boards = remember(allBoards, currentUserId) {
        allBoards.mapNotNull { board ->
            val filteredLists = board.lists.mapNotNull { taskList ->
                val cardsFromOthers = taskList.cards.filter { card ->
                    card.createdBy != currentUserId
                }
                if (cardsFromOthers.isNotEmpty()) taskList.copy(cards = cardsFromOthers) else null
            }

            if (filteredLists.isNotEmpty()) board.copy(lists = filteredLists) else null
        }
    }

    LaunchedEffect(userEmail) {
        if (userEmail.isNotEmpty()) {
            assignedWorkViewModel.loadAssignedWork(userEmail)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "My Tasks",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.white)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = colorResource(id = R.color.white)
                        )
                    }
                },
                actions = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorResource(id = R.color.yellow_accent)
                )
            )
        }
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading && boards.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = colorResource(id = R.color.blue_primary))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Loading your tasks...", fontSize = 14.sp)
                        }
                    }
                }

                error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = error ?: "Unknown error",
                                fontSize = 16.sp,
                                color = colorResource(id = R.color.dark_gray)
                            )
                        }
                    }
                }

                boards.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No tasks from others",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorResource(id = R.color.dark_gray)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tasks assigned to you by teammates will appear here",
                                fontSize = 14.sp,
                                color = colorResource(id = R.color.dark_gray)
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(boards, key = { it.boardId }) { board ->
                            AssignedBoardItem(
                                board = board,
                                navController = navController
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignedBoardItem(
    board: AssignedBoardUi,
    navController: NavController
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable {
                navController.navigate("assigned_board_detail/${board.boardId}")
            },
        shape = RoundedCornerShape(12.dp),
        elevation = cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorResource(id = R.color.white)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colorResource(id = R.color.teal_primary)),
                contentAlignment = Alignment.Center
            ) {
                if (board.boardImage.isNotEmpty()) {
                    AsyncImage(
                        model = board.boardImage,
                        contentDescription = "Board Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = board.boardName.take(1).uppercase(),
                        color = colorResource(id = R.color.white),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = board.boardName.ifEmpty { "Untitled Board" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = board.createdByName.ifEmpty { "Unknown" },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraLight
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignedBoardDetailScreen(
    navController: NavController,
    boardId: String,
    assignedWorkViewModel: AssignedWorkViewModel,
    cardViewModel: CardViewModel
) {
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    val allBoards by assignedWorkViewModel.assignedBoards

    // ✅ createdBy is UID, so compare only with currentUserId (not email)
    val board = remember(allBoards, boardId, currentUserId) {
        allBoards.find { it.boardId == boardId }?.let { foundBoard ->
            val filteredLists = foundBoard.lists.mapNotNull { taskList ->
                val cardsFromOthers = taskList.cards.filter { card ->
                    card.createdBy != currentUserId
                }
                if (cardsFromOthers.isNotEmpty()) taskList.copy(cards = cardsFromOthers) else null
            }

            if (filteredLists.isNotEmpty()) foundBoard.copy(lists = filteredLists) else null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = board?.boardName ?: "Tasks",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorResource(id = R.color.yellow_accent)
                )
            )
        }
    ) { paddingValues ->
        if (board != null) {
            LazyRow(
                contentPadding = paddingValues,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                items(board.lists, key = { it.taskListId }) { taskList ->
                    AssignedTaskListCard(
                        taskList = taskList,
                        boardId = boardId,
                        boardName = board.boardName,
                        navController = navController,
                        cardViewModel = cardViewModel
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("No tasks from others in this board")
            }
        }
    }
}

@Composable
fun AssignedTaskListCard(
    taskList: AssignedTaskListUi,
    boardId: String,
    boardName: String,
    navController: NavController,
    cardViewModel: CardViewModel
) {
    val cardHeight = 80.dp
    val headerHeight = 60.dp
    val padding = 32.dp
    val minHeight = 300.dp

    val calculatedHeight = headerHeight + padding + (cardHeight * taskList.cards.size)
    val finalHeight = if (calculatedHeight > minHeight) calculatedHeight else minHeight

    Card(
        modifier = Modifier
            .width(300.dp)
            .height(finalHeight),
        colors = CardDefaults.cardColors(containerColor = taskList.taskListColor),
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
                    taskList.taskListName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = taskList.taskListColor.complementary()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                taskList.cards.forEach { card ->
                    AssignedTaskCardItem(
                        card = card,
                        listBackgroundColor = taskList.taskListColor,
                        boardId = boardId,
                        boardName = boardName,
                        listName = taskList.taskListName,
                        navController = navController,
                        cardViewModel = cardViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun AssignedTaskCardItem(
    card: AssignedCardUi,
    listBackgroundColor: Color,
    boardId: String,
    boardName: String,
    listName: String,
    navController: NavController,
    cardViewModel: CardViewModel
) {
    val cardColor = card.color
    val hasCustomColor = cardColor != Color.White

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clickable {
                cardViewModel.setCardDetail(
                    cardId = card.cardId,
                    cardTitle = card.title,
                    listColor = cardColor,
                    boardId = boardId,
                    taskListId = card.taskListId,
                    createdBy = card.createdBy
                )
                navController.navigate("${Screen.CardDetailScreen.route}/${card.cardId}")
            },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasCustomColor) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .background(
                            color = cardColor,
                            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                        )
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        start = if (hasCustomColor) 12.dp else 16.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    )
            ) {
                Text(
                    card.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Created by ${card.createdByName.ifEmpty { "Unknown" }}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.Gray
                )
            }
        }
    }
}
