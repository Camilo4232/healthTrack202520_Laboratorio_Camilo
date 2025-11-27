package com.example.healthtrack.Domain.Laboratory

import com.example.healthtrack.DB.Laboratory.LaboratoryRepository
import com.example.healthtrack.Model.Laboratory.LaboratoryRecomendation
import com.example.healthtrack.Model.Laboratory.LaboratoryResult
import com.example.healthtrack.Model.Laboratory.LaboratoryResultDetail

/**
 * Casos de uso para el módulo de Laboratorio
 */
class RegisterLaboratoryResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(result: LaboratoryResult): Result<Long> {
        return try {
            // Validar datos
            val validation = LaboratoryValidator.validateLaboratoryRegistration(
                result.idTreatmentDetails,
                result.value
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val id = repository.insertLaboratoryResult(result)
                    if (id > 0) {
                        Result.success(id)
                    } else {
                        Result.failure(Exception("Error al registrar el resultado"))
                    }
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Caso de uso: Actualizar resultado de laboratorio
 */
class UpdateLaboratoryResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(id: Int, newValue: String): Result<Int> {
        return try {
            // Obtener resultado actual
            val currentResult = repository.getLaboratoryResultById(id)
                ?: return Result.failure(Exception("Resultado no encontrado"))

            // Validar actualización
            val validation = LaboratoryValidator.validateLaboratoryUpdate(
                newValue,
                currentResult.status
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val rows = repository.updateLaboratoryResult(id, newValue)
                    if (rows > 0) {
                        Result.success(rows)
                    } else {
                        Result.failure(Exception("Error al actualizar el resultado"))
                    }
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Caso de uso: Inactivar resultado de laboratorio
 */
class InactivateLaboratoryResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(id: Int): Result<Int> {
        return try {
            // Obtener resultado actual
            val currentResult = repository.getLaboratoryResultById(id)
                ?: return Result.failure(Exception("Resultado no encontrado"))

            // Validar inactivación
            val validation = LaboratoryValidator.validateLaboratoryInactivation(currentResult.status)

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val rows = repository.inactivateLaboratoryResult(id)
                    if (rows > 0) {
                        Result.success(rows)
                    } else {
                        Result.failure(Exception("Error al inactivar el resultado"))
                    }
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Caso de uso: Obtener historial de laboratorio
 */
class GetLaboratoryHistoryUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(): Result<List<LaboratoryResultDetail>> {
        return try {
            val results = repository.getLaboratoryHistoryWithDetails()
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Caso de uso: Registrar recomendación
 */
class RegisterRecomendationUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(recomendation: LaboratoryRecomendation): Result<Long> {
        return try {
            // Obtener resultado de laboratorio
            val labResult = repository.getLaboratoryResultById(recomendation.idLaboratoryResult)
                ?: return Result.failure(Exception("Resultado de laboratorio no encontrado"))

            // Validar recomendación
            val validation = LaboratoryValidator.validateRecomendationRegistration(
                recomendation.recomendation,
                labResult.status
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val id = repository.insertRecomendation(recomendation)
                    if (id > 0) {
                        Result.success(id)
                    } else {
                        Result.failure(Exception("Error al registrar la recomendación"))
                    }
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Caso de uso: Obtener recomendaciones de un resultado
 */
class GetRecomendationsByResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(resultId: Int): Result<List<LaboratoryRecomendation>> {
        return try {
            val recomendations = repository.getRecomendationsByResultId(resultId)
            Result.success(recomendations)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
