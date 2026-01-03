package com.example.tryit.viewmodel

import androidx.lifecycle.ViewModel
import com.example.tryit.data.UserInfoData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class UserInfoViewModel : ViewModel() {

    // Use a single MutableStateFlow to hold the entire UserInfoData
    private val _userInfo = MutableStateFlow(UserInfoData())
    val userInfo: StateFlow<UserInfoData> = _userInfo.asStateFlow()

    // Individual update functions
    fun updateId(value: String) {
        _userInfo.update { it.copy(id = value) }
    }

    fun updateName(value: String) {
        _userInfo.update { it.copy(name = value) }
    }

    fun updateEmail(value: String) {
        _userInfo.update { it.copy(email = value) }
    }

    fun updateImage(value: String) {
        _userInfo.update { it.copy(image = value) }
    }

    fun updateMobile(value: Long) {
        _userInfo.update { it.copy(mobile = value) }
    }

    // Optional: Reset user info
    fun clearUserInfo() {
        _userInfo.value = UserInfoData()
    }
}