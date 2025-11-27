package com.example.healthtrack.Model.Laboratory

/**
 * Modelo de datos para Recomendación de Laboratorio
 */
data class LaboratoryRecomendation(
    val id: Int? = null,
    val idLaboratoryResult: Int,
    val recomendation: String
)
