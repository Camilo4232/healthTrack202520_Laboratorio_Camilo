package com.example.healthtrack.Model.Laboratory

/**
 * Modelo extendido para visualización de resultados de laboratorio
 */
data class LaboratoryResultDetail(
    val id: Int,
    val idTreatmentDetails: Int,
    val value: String,
    val status: String,
    val treatmentDescription: String,
    val patientName: String,
    val patientDocument: String,
    val recomendations: List<LaboratoryRecomendation> = emptyList()
)
