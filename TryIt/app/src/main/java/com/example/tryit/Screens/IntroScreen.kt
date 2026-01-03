package com.example.tryit.Screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.tryit.R
import com.example.tryit.navigation.Screen
import com.example.tryit.ui.theme.MainFont

    @Composable
    fun IntroScreen(navController: NavController){
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "TryIt", fontFamily = MainFont, fontSize = 60.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Image(
                painter = painterResource(id = R.drawable.intro_image),
                contentDescription = "intro_image"
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Let's Get Started!", fontSize = 30.sp)
            Text(text = "Collaborate and Plan together Across Muliple Devices on TryIt minimalis inerface", fontSize = 18.sp, fontWeight = FontWeight.ExtraLight, color = colorResource(id = R.color.dark_gray), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { navController.navigate(Screen.SignInScreen.route) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorResource(id = R.color.blue_primary),
                    contentColor = colorResource(id = R.color.white)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 10.dp,
                    pressedElevation = 15.dp
                ),
            ) {
                Text("Sign In", fontSize = 20.sp)
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { navController.navigate(Screen.SignUpScreen.route) },
                shape = RoundedCornerShape(12.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 10.dp,
                    pressedElevation = 15.dp
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorResource(id = R.color.white),
                    contentColor = colorResource(id = R.color.blue_primary)
                ),
                border = BorderStroke(
                    width = 2.dp,
                    color = colorResource(id = R.color.blue_primary)
                ),
            ) {
                Text("Sign Up", fontSize = 20.sp)
            }
        }
    }
