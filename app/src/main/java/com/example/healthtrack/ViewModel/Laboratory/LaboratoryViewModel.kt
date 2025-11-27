package com.example.healthtrack.ViewModel.Laboratory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.healthtrack.DB.Laboratory.LaboratoryRepository
import com.example.healthtrack.Domain.Laboratory.*
import com.example.healthtrack.Model.Laboratory.*

/**
 * ViewModel para el módulo de Laboratorio
 *
 * Versión integrada:
 *  - Usa DTOs (PatientDTO, AttentionDTO, TreatmentDetailDTO) que leen datos reales.
 *  - Se asume que otros módulos (citas, emergencias, pacientes)
 *    proveen el id_treatment_details válido a esta capa.
 */
class LaboratoryViewModel(application: Application) : AndroidViewModel(application) {

    // Repositorio del módulo de laboratorio
    private val repository = LaboratoryRepository(application)


    private val registerLabResultUseCase = RegisterLaboratoryResultUseCase(repository)
    private val updateLabResultUseCase = UpdateLaboratoryResultUseCase(repository)
    private val inactivateLabResultUseCase = InactivateLaboratoryResultUseCase(repository)
    private val getLabHistoryUseCase = GetLaboratoryHistoryUseCase(repository)


    private val registerRecomendationUseCase = RegisterRecomendationUseCase(repository)
    private val getRecomendationsUseCase = GetRecomendationsByResultUseCase(repository)
    // Si en tu dominio existe un UpdateRecomendationUseCase o DeleteRecomendationUseCase,
    // aquí los puedes inyectar de la misma forma.


    // LiveData


    private val _laboratoryResults = MutableLiveData<List<LaboratoryResultDetail>>()
    val laboratoryResults: LiveData<List<LaboratoryResultDetail>> = _laboratoryResults

    private val _currentResult = MutableLiveData<LaboratoryResult?>()
    val currentResult: LiveData<LaboratoryResult?> = _currentResult

    private val _recomendations = MutableLiveData<List<LaboratoryRecomendation>>()
    val recomendations: LiveData<List<LaboratoryRecomendation>> = _recomendations

    private val _operationResult = MutableLiveData<Result<String>?>()
    val operationResult: LiveData<Result<String>?> = _operationResult

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    private val _selectedPatient = MutableLiveData<PatientDTO?>()
    val selectedPatient: LiveData<PatientDTO?> = _selectedPatient

    private val _attentions = MutableLiveData<List<AttentionDTO>>()
    val attentions: LiveData<List<AttentionDTO>> = _attentions


    // OPERACIONES SOBRE RESULTADOS DE LABORATORIO


    /**
     * Registra un nuevo resultado de laboratorio.
     * Se espera que el objeto LaboratoryResult ya venga con:
     *  - idTreatmentDetails válido (proveído por otros módulos)
     *  - value en el formato que el caso de uso normaliza.
     */
    fun registerLaboratoryResult(result: LaboratoryResult) {
        _loading.value = true
        val useCaseResult = registerLabResultUseCase(result)
        _operationResult.value = useCaseResult.map { "Resultado registrado exitosamente con ID: $it" }
        _loading.value = false

        // Recargar historial si fue exitoso
        if (useCaseResult.isSuccess) {
            loadLaboratoryHistory()
        }
    }

    /**
     * Actualiza un resultado de laboratorio (solo el valor).
     */
    fun updateLaboratoryResult(id: Int, newValue: String) {
        _loading.value = true
        val useCaseResult = updateLabResultUseCase(id, newValue)
        _operationResult.value = useCaseResult.map { "Resultado actualizado exitosamente" }
        _loading.value = false

        // Recargar historial si fue exitoso
        if (useCaseResult.isSuccess) {
            loadLaboratoryHistory()
            loadResultById(id)
        }
    }

    /**
     * Inactiva un resultado de laboratorio (eliminación lógica).
     */
    fun inactivateLaboratoryResult(id: Int) {
        _loading.value = true
        val useCaseResult = inactivateLabResultUseCase(id)
        _operationResult.value = useCaseResult.map { "Resultado inactivado exitosamente" }
        _loading.value = false

        // Recargar historial si fue exitoso
        if (useCaseResult.isSuccess) {
            loadLaboratoryHistory()
        }
    }

    /**
     * Carga el historial completo de laboratorio con detalles:
     *  - Tratamiento (descripción)
     *  - Paciente (nombre, documento)
     *  - Recomendaciones asociadas
     */
    fun loadLaboratoryHistory() {
        _loading.value = true
        val useCaseResult = getLabHistoryUseCase()
        useCaseResult.onSuccess { _laboratoryResults.value = it }
        useCaseResult.onFailure { _operationResult.value = Result.failure(it) }
        _loading.value = false
    }

    /**
     * Carga un resultado específico por ID.
     */
    fun loadResultById(id: Int) {
        _loading.value = true
        try {
            val result = repository.getLaboratoryResultById(id)
            _currentResult.value = result
            if (result == null) {
                _operationResult.value = Result.failure(Exception("Resultado no encontrado"))
            }
        } catch (e: Exception) {
            _operationResult.value = Result.failure(e)
        } finally {
            _loading.value = false
        }
    }


    // OPERACIONES SOBRE RECOMENDACIONES

    /**
     * Registra una nueva recomendación para un resultado dado.
     */
    fun registerRecomendation(recomendation: LaboratoryRecomendation) {
        _loading.value = true
        val useCaseResult = registerRecomendationUseCase(recomendation)
        _operationResult.value = useCaseResult.map { "Recomendación registrada exitosamente" }
        _loading.value = false

        // Recargar recomendaciones si fue exitoso
        if (useCaseResult.isSuccess) {
            loadRecomendations(recomendation.idLaboratoryResult)
        }
    }

    /**
     * Carga las recomendaciones de un resultado específico.
     */
    fun loadRecomendations(resultId: Int) {
        _loading.value = true
        val useCaseResult = getRecomendationsUseCase(resultId)
        useCaseResult.onSuccess { _recomendations.value = it }
        useCaseResult.onFailure { _operationResult.value = Result.failure(it) }
        _loading.value = false
    }




    // MÉTODOS PARA LABORATORYATTENTIONHISTORYACTIVITY
    // Usan DTOs que leen datos reales de las tablas del proyecto


    /**
     * Obtiene una atención (cita/emergencia) por ID.
     * Usado por LaboratoryAttentionHistoryActivity.
     */
    fun getAttentionById(attentionId: Int): AttentionDTO? {
        return try {
            repository.getAttentionById(attentionId)
        } catch (e: Exception) {
            _operationResult.value = Result.failure(e)
            null
        }
    }

    /**
     * Obtiene los tratamientos de laboratorio asociados a una atención.
     * Usado por LaboratoryAttentionHistoryActivity.
     */
    fun getTreatmentsByAttention(attentionId: Int): List<TreatmentDetailDTO> {
        return try {
            repository.getTreatmentDetailsByAttention(attentionId)
        } catch (e: Exception) {
            _operationResult.value = Result.failure(e)
            emptyList()
        }
    }

    /**
     * Obtiene los resultados de laboratorio de un tratamiento específico.
     * Transforma LaboratoryResult a LaboratoryResultDetail incluyendo recomendaciones.
     * Usado por LaboratoryAttentionHistoryActivity.
     */
    fun getResultsByTreatment(treatmentId: Int): List<LaboratoryResultDetail> {
        return try {
            val results = repository.getLaboratoryResultsByTreatmentDetail(treatmentId)
            results.map { result ->
                val recomendations = repository.getRecomendationsByResultId(result.id)
                LaboratoryResultDetail(
                    id = result.id,
                    idTreatmentDetails = result.idTreatmentDetails,
                    value = result.value,
                    status = result.status,
                    treatmentDescription = "Tratamiento #${result.idTreatmentDetails}",
                    patientName = "N/A",
                    patientDocument = "N/A",
                    recomendations = recomendations
                )
            }
        } catch (e: Exception) {
            _operationResult.value = Result.failure(e)
            emptyList()
        }
    }

    /**
     * Obtiene los tratamientos de una atención que NO tienen resultado registrado.
     * Usado por LaboratoryRegisterResultActivity.
     */
    fun getTreatmentsWithoutResults(attentionId: Int): List<TreatmentDetailDTO> {
        return try {
            val allTreatments = repository.getTreatmentDetailsByAttention(attentionId)
            val allResults = repository.getAllActiveLaboratoryResults()

            // Filtrar tratamientos que NO tienen resultados
            val treatmentIdsWithResults = allResults.map { it.idTreatmentDetails }.toSet()
            allTreatments.filter { it.id !in treatmentIdsWithResults }
        } catch (e: Exception) {
            _operationResult.value = Result.failure(e)
            emptyList()
        }
    }

    // =========================================================
    // MÉTODOS PARA LABORATORYREGISTERACTIVITY
    // Búsqueda de pacientes y atenciones
    // =========================================================

    /**
     * Busca un paciente por documento.
     * Usado por LaboratoryRegisterActivity.
     */
    fun searchPatientByDocument(document: String) {
        _loading.value = true
        try {
            val patient = repository.getPatientByDocument(document)
            _selectedPatient.value = patient
            if (patient == null) {
                _operationResult.value = Result.failure(Exception("Paciente no encontrado"))
            }
        } catch (e: Exception) {
            _selectedPatient.value = null
            _operationResult.value = Result.failure(e)
        } finally {
            _loading.value = false
        }
    }

    /**
     * Carga las atenciones (citas/emergencias) de un paciente.
     * Usado por LaboratoryRegisterActivity.
     */
    fun loadAttentionsByPatient(patientId: Int) {
        _loading.value = true
        try {
            val attentionsList = repository.getAttentionsByPatient(patientId)
            _attentions.value = attentionsList
            if (attentionsList.isEmpty()) {
                _operationResult.value = Result.failure(Exception("No hay atenciones para este paciente"))
            }
        } catch (e: Exception) {
            _attentions.value = emptyList()
            _operationResult.value = Result.failure(e)
        } finally {
            _loading.value = false
        }
    }

    // =========================================================
    // UTILIDADES
    // =========================================================

    /**
     * Limpia el resultado de la operación actual
     * (útil después de mostrar un Snackbar/Toast).
     */
    fun clearOperationResult() {
        _operationResult.value = null
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }
}
