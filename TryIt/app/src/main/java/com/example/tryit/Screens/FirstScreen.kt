package com.example.tryit.Screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.tryit.BoardItem
import com.example.tryit.FireStore.FirestoreManager
import com.example.tryit.R
import com.example.tryit.data.UserInfoData
import com.example.tryit.navigation.Screen
import com.example.tryit.topAppBar
import com.example.tryit.ui.theme.MainFont
import com.example.tryit.viewmodel.BoardViewModel
import com.example.tryit.viewmodel.UserInfoViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@Composable
fun FirstScreen(
    navController: NavController,
    viewModel: UserInfoViewModel,
    boardViewModel: BoardViewModel
) {
    val boards by boardViewModel.boards
    val isLoading by boardViewModel.isLoading

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Collect the whole user info
    val userInfo by viewModel.userInfo.collectAsState()

    // ✅ Firestore call ONLY ONCE
    LaunchedEffect(userInfo.id) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        // Load user info only once
        if (uid != null && userInfo.id.isEmpty()) {
            FirestoreManager().getDataById(uid, viewModel)
        }

        // Load boards ONLY when userId is available
        if (userInfo.id.isNotEmpty()) {
            boardViewModel.loadBoardsForUser(userInfo.id)
        }
    }

    Log.d("Check", "UserInfo: $userInfo")

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                // ✅ FIX: pass drawerState here
                Drawer(userInfo = userInfo, navController = navController, drawerState = drawerState)
            }
        }
    ) {
        Scaffold(
            floatingActionButton = {
                Button(
                    onClick = { navController.navigate(Screen.BoardScreen.route) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(id = R.color.red_accent)
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(56.dp)
                ) {
                    Text(
                        text = "+",
                        fontSize = 24.sp,
                        color = colorResource(id = R.color.white),
                        textAlign = TextAlign.Center
                    )
                }
            },
            topBar = { topAppBar(drawerState, scope) }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (isLoading && boards.isEmpty()) {
                    // Show loading indicator when initially loading
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colorResource(id = R.color.blue_primary)
                        )
                    }
                } else if (boards.isEmpty()) {
                    // Show empty state
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No boards yet",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorResource(id = R.color.dark_gray)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap + to create your first board",
                                fontSize = 14.sp,
                                color = colorResource(id = R.color.dark_gray)
                            )
                        }
                    }
                } else {
                    // Show boards list
                    LazyColumn {
                        items(
                            items = boards,
                            key = { it.id }
                        ) { board ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart ||
                                        value == SwipeToDismissBoxValue.StartToEnd
                                    ) {
                                        // Only allow creator to delete
                                        if (board.createdBy == userInfo.id) {
                                            boardViewModel.deleteBoard(board)
                                            true
                                        } else {
                                            false // Prevent deletion if not creator
                                        }
                                    } else false
                                }
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = board.createdBy == userInfo.id,
                                enableDismissFromEndToStart = board.createdBy == userInfo.id,
                                backgroundContent = {
                                    if (board.createdBy == userInfo.id) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(end = 24.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = colorResource(id = R.color.red_accent)
                                            )
                                        }
                                    }
                                },
                                content = {
                                    BoardItem(
                                        board = board,
                                        navController = navController
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Drawer(
    userInfo: UserInfoData,
    navController: NavController,
    drawerState: DrawerState
) {
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(id = R.color.white))
    ) {
        // -------- Profile Section --------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorResource(id = R.color.blue_primary))
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(colorResource(id = R.color.dark_gray)),
                contentAlignment = Alignment.Center
            ) {
                if (userInfo.image.isNotEmpty()) {
                    AsyncImage(
                        model = userInfo.image,
                        contentDescription = "Profile Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = "Profile Icon",
                        tint = colorResource(id = R.color.white),
                        modifier = Modifier.size(80.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = userInfo.name.ifEmpty { "User" },
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                fontFamily = MainFont,
                color = colorResource(id = R.color.white)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        DrawerItem(
            icon = Icons.Default.Home,
            title = "My Home"
        ) {
            scope.launch { drawerState.close() }
            navController.navigate(Screen.FirstScreen.route)
        }

        // ✅ Assigned Work / My Tasks
        DrawerItem(
            icon = Icons.Default.List,
            title = "My Tasks"
        ) {
            scope.launch { drawerState.close() }
            navController.navigate(Screen.AssignedWorkScreen.route)
        }

        DrawerItem(
            iconPainter = painterResource(id = R.drawable.outline_no_accounts_24),
            title = "Sign Out"
        ) {
            FirebaseAuth.getInstance().signOut()
            navController.navigate(Screen.IntroScreen.route) {
                popUpTo(0)
            }
        }
    }
}

@Composable
fun DrawerItem(
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            icon != null -> Icon(
                icon,
                contentDescription = title,
                tint = colorResource(id = R.color.blue_primary)
            )

            iconPainter != null -> Icon(
                painter = iconPainter,
                contentDescription = title,
                tint = colorResource(id = R.color.blue_primary)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = colorResource(id = R.color.black)
        )
    }
}
