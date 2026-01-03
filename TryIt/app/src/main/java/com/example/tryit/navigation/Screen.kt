package com.example.tryit.navigation

import android.net.Uri

sealed class Screen(val route: String){
    object SignInScreen : Screen("sign_in_screen")
    object SignUpScreen : Screen("sign_up_screen")
    object IntroScreen : Screen("intro_screen")
    object UserInfoScreen : Screen("user_info_screen")
    object FirstScreen : Screen("first_screen")
    object BoardScreen : Screen("board_screen")
    object CardDetailScreen : Screen("card_detail_screen")

    object AssignedWorkScreen : Screen("assigned_work_screen")
    object AssignedBoardDetailScreen : Screen("assigned_board_detail/{boardId}") {
        fun createRoute(boardId: String) = "assigned_board_detail/$boardId"
    }
    object TaskScreen : Screen("task_screen")
}
