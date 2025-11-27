package com.example.healthtrack.Model.Laboratory

/**
 * Representa una cita médica o emergencia con su estado
 */
data class AttentionDTO(
    val id: Int = 0,
    val idPatient: Int,
    val type: String, // "APPOINTMENT" o "EMERGENCY"
    val status: String, // "PENDING", "IN_PROGRESS", "COMPLETED"
    val date: String
) {
    /**
     * Verifica si la atención está finalizada
     */
    fun isCompleted(): Boolean = status == "COMPLETED"

    /**
     * Verifica si la atención permite registrar resultados
     */
    fun allowsLaboratoryResults(): Boolean = status in listOf("PENDING", "IN_PROGRESS")
}
