package com.example.healthtrack.Model.Util

//Class to validate user login
data class UserLogin(
    val isValid: Boolean,
    val role: String? = null,
    val idPatient: Int? = null,
    val idDoctor: Int? = null,
    val message: String? = null
)