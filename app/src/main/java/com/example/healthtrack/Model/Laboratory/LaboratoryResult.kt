package com.example.healthtrack.Model.Laboratory

import com.example.healthtrack.DB.Laboratory.ConstDbLaboratory

/**
 * Modelo de datos para Resultado de Laboratorio
 */
data class LaboratoryResult(
    val id: Int = 0,
    val idTreatmentDetails: Int,
    val value: String,
    val status: String = ConstDbLaboratory.STATUS_ACTIVE
)
