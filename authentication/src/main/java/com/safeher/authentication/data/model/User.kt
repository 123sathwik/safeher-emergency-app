package com.safeher.authentication.data.model

data class User(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val guardian1: String = "",
    val guardian2: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val safetyStatus: String = "ACTIVE"
)
