package com.example.tryit.data

data class BoardData(
    val id: String = "",
    val name: String = "",
    val image: String = "",
    val createdBy: String = "",
    val assignedTo: ArrayList<String> = arrayListOf()
)