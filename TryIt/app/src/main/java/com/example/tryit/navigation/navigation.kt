package com.example.tryit.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tryit.Screens.AddTaskScreen
import com.example.tryit.Screens.AssignedBoardDetailScreen
import com.example.tryit.Screens.AssignedWorkScreen
import com.example.tryit.Screens.BoardScreen
import com.example.tryit.Screens.CardDetailScreen
import com.example.tryit.Screens.FirstScreen
import com.example.tryit.Screens.IntroScreen
import com.example.tryit.Screens.SignInScreen
import com.example.tryit.Screens.SignUpScreen
import com.example.tryit.Screens.UserInfoScreen
import com.example.tryit.viewmodel.AssignedWorkViewModel
import com.example.tryit.viewmodel.BoardViewModel
import com.example.tryit.viewmodel.CardViewModel
import com.example.tryit.viewmodel.TaskViewModel
import com.example.tryit.viewmodel.UserInfoViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

@Composable
fun Navigation() {
    val navController = rememberNavController()

    val userInfoViewModel: UserInfoViewModel = viewModel()
    val boardViewModel: BoardViewModel = viewModel()
    val cardViewModel: CardViewModel = viewModel()
    val assignedWorkViewModel: AssignedWorkViewModel = viewModel()

    val currentUser = remember { mutableStateOf<FirebaseUser?>(null) }

    LaunchedEffect(Unit) {
        currentUser.value = FirebaseAuth.getInstance().currentUser
    }

    val startDestination = if (currentUser.value != null) {
        Screen.FirstScreen.route
    } else {
        Screen.IntroScreen.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.IntroScreen.route) { IntroScreen(navController) }
        composable(Screen.SignInScreen.route) { SignInScreen(navController, userInfoViewModel) }
        composable(Screen.SignUpScreen.route) { SignUpScreen(navController, userInfoViewModel) }
        composable(Screen.UserInfoScreen.route) { UserInfoScreen(navController, userInfoViewModel) }

        composable(Screen.FirstScreen.route) {
            FirstScreen(
                navController = navController,
                viewModel = userInfoViewModel,
                boardViewModel = boardViewModel
            )
        }

        composable(Screen.BoardScreen.route) {
            BoardScreen(navController, boardViewModel, userInfoViewModel)
        }

        // ✅ Main Assigned Work Screen (shows list of boards with assigned cards)
        composable(Screen.AssignedWorkScreen.route) {
            AssignedWorkScreen(
                navController = navController,
                assignedWorkViewModel = assignedWorkViewModel,
                cardViewModel = cardViewModel
            )
        }

        // ✅ Assigned Board Detail Screen (shows task lists for a specific board)
        composable(
            route = "assigned_board_detail/{boardId}",
            arguments = listOf(navArgument("boardId") { type = NavType.StringType })
        ) { backStackEntry ->
            val boardId = backStackEntry.arguments?.getString("boardId") ?: ""
            AssignedBoardDetailScreen(
                navController = navController,
                boardId = boardId,
                assignedWorkViewModel = assignedWorkViewModel,
                cardViewModel = cardViewModel
            )
        }

        composable(
            route = "${Screen.CardDetailScreen.route}/{cardId}",
            arguments = listOf(navArgument("cardId") { type = NavType.StringType })
        ) { backStackEntry ->
            val cardId = backStackEntry.arguments?.getString("cardId") ?: ""
            CardDetailScreen(
                navController = navController,
                cardViewModel = cardViewModel,
                cardId = cardId
            )
        }

        composable(
            route = "tasks/{boardId}",
            arguments = listOf(navArgument("boardId") { type = NavType.StringType })
        ) { backStackEntry ->
            val boardId = backStackEntry.arguments?.getString("boardId") ?: return@composable

            val taskViewModel: TaskViewModel = viewModel(key = "TaskVM_$boardId")

            AddTaskScreen(
                navController = navController,
                viewModel = taskViewModel,
                boardId = boardId,
                cardViewModel = cardViewModel
            )
        }
    }
}