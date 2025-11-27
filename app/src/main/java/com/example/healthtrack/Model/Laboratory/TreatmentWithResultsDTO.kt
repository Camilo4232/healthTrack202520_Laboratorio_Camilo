package com.example.healthtrack.Model.Laboratory

/**
 * Usado para mostrar el historial completo de un tratamiento con sus resultados y recomendaciones
 */
data class TreatmentWithResultsDTO(
    val treatment: TreatmentDetailDTO,
    val results: List<LaboratoryResultDetail>
)
