package com.example.healthtrack.Model.Laboratory

/**
 * Representa un paciente con su información básica
 */
data class PatientDTO(
    val id: Int = 0,
    val firstName: String,
    val lastName: String,
    val document: String,
    val documentType: String = "CC"
) {
    /**
     * Obtiene el nombre completo del paciente
     */
    fun getFullName(): String = "$firstName $lastName"
}
