package com.example.data

data class Student(
    val id: String = "",
    val name: String = "",
    val pickedUp: Boolean = false,
    val isAdmin: Boolean = false
)

data class MealStatus(
    val text: String = "Not set yet",
    val updatedAt: Long? = null
)

data class BulletinPost(
    val id: String = "",
    val author: String = "",
    val text: String = "",
    val status: String = "pending", // "pending" or "approved"
    val timestamp: Long = 0L
)
