package com.example.healthtrack.Model.Laboratory

/**
 * Representa un detalle de tratamiento asociado a una cita/emergencia
 */
data class TreatmentDetailDTO(
    val id: Int = 0,
    val idAppointmentEmergency: Int,
    val description: String,
    val isLaboratory: String = "YES"
) {

    /**
     * Verifica si este detalle corresponde a un servicio de laboratorio
     */
    fun isLabService(): Boolean = isLaboratory == "YES"
}