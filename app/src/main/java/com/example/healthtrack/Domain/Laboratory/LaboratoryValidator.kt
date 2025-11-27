package com.example.healthtrack.Domain.Laboratory

import com.example.healthtrack.DB.Laboratory.ConstDbLaboratory

/**
 * Validador de reglas de negocio para el módulo de Laboratorio
 */
object LaboratoryValidator {

    // Estado de atención finalizada según el resto del sistema
    private const val ATTENTION_STATUS_COMPLETED = "COMPLETED"

    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val message: String) : ValidationResult()
    }

    /**
     * Valida el registro de un resultado de laboratorio
     */
    fun validateLaboratoryRegistration(
        idTreatmentDetail: Int,
        value: String,
        attentionStatus: String? = null
    ): ValidationResult {
        // Validar que la atención no esté finalizada
        if (attentionStatus == ATTENTION_STATUS_COMPLETED) {
            return ValidationResult.Error("No se pueden registrar resultados en atenciones finalizadas")
        }

        // Validar que el ID del tratamiento sea válido
        if (idTreatmentDetail <= 0) {
            return ValidationResult.Error("Debe seleccionar un examen de laboratorio válido")
        }

        // Validar que el valor no esté vacío
        if (value.isBlank()) {
            return ValidationResult.Error("Debe ingresar un valor para el resultado")
        }

        // Validar longitud del valor
        if (value.length > ConstDbLaboratory.MAX_VALUE_LENGTH) {
            return ValidationResult.Error("El valor no puede superar ${ConstDbLaboratory.MAX_VALUE_LENGTH} caracteres")
        }

        return ValidationResult.Success
    }

    /**
     * Valida la actualización de un resultado de laboratorio
     */
    fun validateLaboratoryUpdate(
        newValue: String,
        currentStatus: String,
        attentionStatus: String? = null
    ): ValidationResult {
        // Validar que la atención no esté finalizada
        if (attentionStatus == ATTENTION_STATUS_COMPLETED) {
            return ValidationResult.Error("No se pueden modificar resultados en atenciones finalizadas")
        }

        // Validar que el resultado esté activo
        if (currentStatus != ConstDbLaboratory.STATUS_ACTIVE) {
            return ValidationResult.Error("Solo se pueden editar resultados activos")
        }

        // Validar nuevo valor
        if (newValue.isBlank()) {
            return ValidationResult.Error("El valor no puede estar vacío")
        }

        if (newValue.length > ConstDbLaboratory.MAX_VALUE_LENGTH) {
            return ValidationResult.Error("El valor no puede superar ${ConstDbLaboratory.MAX_VALUE_LENGTH} caracteres")
        }

        return ValidationResult.Success
    }

    /**
     * Valida la inactivación de un resultado de laboratorio
     */
    fun validateLaboratoryInactivation(currentStatus: String): ValidationResult {
        // Validar que el resultado esté activo
        if (currentStatus != ConstDbLaboratory.STATUS_ACTIVE) {
            return ValidationResult.Error("El resultado ya está inactivo")
        }

        return ValidationResult.Success
    }

    /**
     * Valida el registro de una recomendación
     * Verifica que la atención no esté finalizada
     */
    fun validateRecomendationRegistration(
        recomendation: String,
        labResultStatus: String,
        attentionStatus: String? = null
    ): ValidationResult {
        // Validar que la atención no esté finalizada
        if (attentionStatus == ATTENTION_STATUS_COMPLETED) {
            return ValidationResult.Error("No se pueden agregar recomendaciones en atenciones finalizadas")
        }

        // Validar que el resultado esté activo
        if (labResultStatus != ConstDbLaboratory.STATUS_ACTIVE) {
            return ValidationResult.Error("Solo se pueden agregar recomendaciones a resultados activos")
        }

        // Validar que la recomendación no esté vacía
        if (recomendation.isBlank()) {
            return ValidationResult.Error("Debe ingresar una recomendación")
        }

        // Validar longitud
        if (recomendation.length > ConstDbLaboratory.MAX_RECOMENDATION_LENGTH) {
            return ValidationResult.Error("La recomendación no puede superar ${ConstDbLaboratory.MAX_RECOMENDATION_LENGTH} caracteres")
        }

        return ValidationResult.Success
    }

    /**
     * Valida que la atención permita operaciones de laboratorio
     */
    fun validateAttentionStatus(attentionStatus: String): ValidationResult {
        if (attentionStatus == ATTENTION_STATUS_COMPLETED) {
            return ValidationResult.Error("La atención está finalizada. No se permiten modificaciones.")
        }
        return ValidationResult.Success
    }
}
