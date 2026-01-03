package com.example.tryit.Screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.tryit.R
import com.example.tryit.navigation.Screen
import com.example.tryit.viewmodel.UserInfoViewModel
import com.example.tryit.emailAuth.AuthInfoData
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "Authenticate"

@Composable
fun SignUpScreen(navController: NavController,
                 viewModel: UserInfoViewModel
) {
    val nameState = remember { mutableStateOf("") }
    val emailState = remember { mutableStateOf("") }
    val passwordState = remember { mutableStateOf("") }
    val isLoadingState = remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = Firebase.auth

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top row with back button and title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                try {
                    navController.navigateUp()
                } catch (e: Exception) {
                    Log.e(TAG, "Navigation error: ${e.message}", e)
                }
            }) {
                Icon(
                    Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Back"
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Sign Up",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Subtitle
        Text(
            text = "Enter your name, email and password to register with us",
            fontSize = 16.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Input card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TextField(
                    value = nameState.value,
                    onValueChange = { nameState.value = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoadingState.value,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = colorResource(id = R.color.black),
                        unfocusedTextColor = colorResource(id = R.color.dark_gray),
                        focusedContainerColor = colorResource(id = R.color.white),
                        unfocusedContainerColor = colorResource(id = R.color.white),
                        focusedIndicatorColor = colorResource(id = R.color.blue_primary),
                        unfocusedIndicatorColor = colorResource(id = R.color.dark_gray)
                    )
                )

                TextField(
                    value = emailState.value,
                    onValueChange = { emailState.value = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoadingState.value,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = colorResource(id = R.color.black),
                        unfocusedTextColor = colorResource(id = R.color.dark_gray),
                        focusedContainerColor = colorResource(id = R.color.white),
                        unfocusedContainerColor = colorResource(id = R.color.white),
                        focusedIndicatorColor = colorResource(id = R.color.blue_primary),
                        unfocusedIndicatorColor = colorResource(id = R.color.dark_gray)
                    )
                )

                TextField(
                    value = passwordState.value,
                    onValueChange = { passwordState.value = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoadingState.value,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = colorResource(id = R.color.black),
                        unfocusedTextColor = colorResource(id = R.color.dark_gray),
                        focusedContainerColor = colorResource(id = R.color.white),
                        unfocusedContainerColor = colorResource(id = R.color.white),
                        focusedIndicatorColor = colorResource(id = R.color.blue_primary),
                        unfocusedIndicatorColor = colorResource(id = R.color.dark_gray)
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(id = R.color.blue_primary),
                        contentColor = colorResource(id = R.color.white)
                    ),
                    onClick = {
                        // Validate inputs
                        when {
                            nameState.value.isBlank() -> {
                                Log.w(TAG, "Sign up attempted with empty name")
                                Toast.makeText(context, "Please enter your name", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            emailState.value.isBlank() -> {
                                Log.w(TAG, "Sign up attempted with empty email")
                                Toast.makeText(context, "Please enter your email", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            passwordState.value.isBlank() -> {
                                Log.w(TAG, "Sign up attempted with empty password")
                                Toast.makeText(context, "Please enter your password", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            passwordState.value.length < 6 -> {
                                Log.w(TAG, "Sign up attempted with weak password")
                                Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                        }

                        // Start account creation
                        isLoadingState.value = true
                        Log.d(TAG, "Starting account creation for email: ${emailState.value}")

                        scope.launch {
                            try {
                                auth.createUserWithEmailAndPassword(emailState.value, passwordState.value).await()

                                val firebaseUser = auth.currentUser

                                if (firebaseUser != null) {
                                    val uid = firebaseUser.uid
                                    val email = firebaseUser.email ?: ""
                                    val name = nameState.value

                                    val userData = AuthInfoData(
                                        uid = uid,
                                        name = name,
                                        email = email
                                    )

                                    Log.d(TAG, "User data created: $userData")
                                }

                                viewModel.updateName(nameState.value)
                                viewModel.updateEmail(emailState.value)


                                Log.i(TAG, "Account created successfully for: ${emailState.value}")
                                Toast.makeText(context, "Account created successfully", Toast.LENGTH_SHORT).show()


                                // Navigate to sign in or home screen
                                try {
                                    navController.navigate(Screen.SignInScreen.route) {
                                        popUpTo(Screen.SignUpScreen.route) { inclusive = true }
                                    }
                                } catch (navException: Exception) {
                                    Log.e(TAG, "Navigation error after signup: ${navException.message}", navException)
                                }
                            } catch (e: FirebaseAuthUserCollisionException) {
                                Log.e(TAG, "Email already in use", e)
                                Toast.makeText(context, "This email is already registered. Please sign in instead.", Toast.LENGTH_LONG).show()
                            } catch (e: FirebaseAuthWeakPasswordException) {
                                Log.e(TAG, "Weak password", e)
                                Toast.makeText(context, "Password is too weak. Use at least 6 characters.", Toast.LENGTH_LONG).show()
                            } catch (e: FirebaseAuthInvalidCredentialsException) {
                                Log.e(TAG, "Invalid email format", e)
                                Toast.makeText(context, "Invalid email format. Please check and try again.", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Log.e(TAG, "Account creation failed: ${e.message}", e)
                                Toast.makeText(context, e.message ?: "An error occurred during sign up", Toast.LENGTH_LONG).show()
                            } finally {
                                isLoadingState.value = false
                                Log.d(TAG, "Account creation process completed")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isLoadingState.value
                ) {
                    if (isLoadingState.value) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(24.dp),
                            color = colorResource(id = R.color.white)
                        )
                    } else {
                        Text(text = "Sign Up", fontSize = 16.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = "Already have an account? ", color = Color.Gray)
            Text(
                text = "Login",
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.blue_primary),
                modifier = Modifier.clickable {
                    try {
                        Log.d(TAG, "Navigating to sign in screen")
                        navController.navigate(Screen.SignInScreen.route)
                    } catch (e: Exception) {
                        Log.e(TAG, "Navigation to sign in failed: ${e.message}", e)
                    }
                }
            )
        }
    }
}