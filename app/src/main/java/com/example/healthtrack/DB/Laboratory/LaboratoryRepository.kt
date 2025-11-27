package com.example.healthtrack.DB.Laboratory

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import com.example.healthtrack.Model.Laboratory.*

/**
 * Repositorio para el módulo de Laboratorio

 */
class LaboratoryRepository(context: Context) {

    private val dbHelper = LaboratoryDatabaseHelper(context)


    // OPERACIONES SOBRE LABORATORY_RESULT

    /**
     * Inserta un nuevo resultado de laboratorio.
     */
    fun insertLaboratoryResult(result: LaboratoryResult): Long {
        val db = dbHelper.writableDatabase

        val normalizedValue = result.value
            .trim()
            .uppercase()
            .take(ConstDbLaboratory.MAX_VALUE_LENGTH)

        val values = ContentValues().apply {
            put(ConstDbLaboratory.COL_LAB_TREATMENT_DETAIL, result.idTreatmentDetails)
            put(ConstDbLaboratory.COL_LAB_VALUE, normalizedValue)
            put(ConstDbLaboratory.COL_LAB_STATUS, result.status)
        }

        return db.insert(ConstDbLaboratory.TABLE_LAB_RESULT, null, values)
    }

    /**
     * Actualiza el valor de un resultado de laboratorio.
     */
    fun updateLaboratoryResult(id: Int, newValue: String): Int {
        val db = dbHelper.writableDatabase

        val normalizedValue = newValue
            .trim()
            .uppercase()
            .take(ConstDbLaboratory.MAX_VALUE_LENGTH)

        val values = ContentValues().apply {
            put(ConstDbLaboratory.COL_LAB_VALUE, normalizedValue)
        }

        return db.update(
            ConstDbLaboratory.TABLE_LAB_RESULT,
            values,
            "${ConstDbLaboratory.COL_LAB_ID} = ?",
            arrayOf(id.toString())
        )
    }

    /**
     * Inactiva un resultado de laboratorio (eliminación lógica).
     */
    fun inactivateLaboratoryResult(id: Int): Int {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(ConstDbLaboratory.COL_LAB_STATUS, ConstDbLaboratory.STATUS_INACTIVE)
        }

        return db.update(
            ConstDbLaboratory.TABLE_LAB_RESULT,
            values,
            "${ConstDbLaboratory.COL_LAB_ID} = ?",
            arrayOf(id.toString())
        )
    }

    /**
     * Obtiene un resultado de laboratorio por su ID.
     */
    fun getLaboratoryResultById(id: Int): LaboratoryResult? {
        val db = dbHelper.readableDatabase

        val cursor = db.query(
            ConstDbLaboratory.TABLE_LAB_RESULT,
            null,
            "${ConstDbLaboratory.COL_LAB_ID} = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        )

        var result: LaboratoryResult? = null
        if (cursor.moveToFirst()) {
            result = cursorToLaboratoryResult(cursor)
        }
        cursor.close()

        return result
    }

    /**
     * Obtiene todos los resultados de laboratorio con estado ACTIVE.
     */
    fun getAllActiveLaboratoryResults(): List<LaboratoryResult> {
        val db = dbHelper.readableDatabase
        val results = mutableListOf<LaboratoryResult>()

        val cursor = db.query(
            ConstDbLaboratory.TABLE_LAB_RESULT,
            null,
            "${ConstDbLaboratory.COL_LAB_STATUS} = ?",
            arrayOf(ConstDbLaboratory.STATUS_ACTIVE),
            null,
            null,
            "${ConstDbLaboratory.COL_LAB_ID} DESC"
        )

        if (cursor.moveToFirst()) {
            do {
                results.add(cursorToLaboratoryResult(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()

        return results
    }

    /**
     * Obtiene resultados de laboratorio por detalle de tratamiento.
     */
    fun getLaboratoryResultsByTreatmentDetail(treatmentDetailId: Int): List<LaboratoryResult> {
        val db = dbHelper.readableDatabase
        val results = mutableListOf<LaboratoryResult>()

        val cursor = db.query(
            ConstDbLaboratory.TABLE_LAB_RESULT,
            null,
            "${ConstDbLaboratory.COL_LAB_TREATMENT_DETAIL} = ?",
            arrayOf(treatmentDetailId.toString()),
            null,
            null,
            "${ConstDbLaboratory.COL_LAB_ID} DESC"
        )

        if (cursor.moveToFirst()) {
            do {
                results.add(cursorToLaboratoryResult(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()

        return results
    }

    /**
     * Obtiene el historial completo de laboratorio con información extendida.
     *
     *
     */
    fun getLaboratoryHistoryWithDetails(): List<LaboratoryResultDetail> {
        val db = dbHelper.readableDatabase
        val results = mutableListOf<LaboratoryResultDetail>()

        val query = """
            SELECT
                lr.${ConstDbLaboratory.COL_LAB_ID},                -- 0
                lr.${ConstDbLaboratory.COL_LAB_TREATMENT_DETAIL}, -- 1
                lr.${ConstDbLaboratory.COL_LAB_VALUE},            -- 2
                lr.${ConstDbLaboratory.COL_LAB_STATUS},           -- 3
                tc.name AS treatment_description,                 -- 4
                (p.first_name || ' ' || p.last_name) AS patient_name, -- 5
                p.document AS patient_document                    -- 6
            FROM ${ConstDbLaboratory.TABLE_LAB_RESULT} lr
            JOIN TREATMENT_DETAILS td
                ON td.id = lr.${ConstDbLaboratory.COL_LAB_TREATMENT_DETAIL}
            JOIN TREATMENT t
                ON t.id = td.id_treatment
            LEFT JOIN APPOINTMENT a
                ON a.id = t.id_appointment
            LEFT JOIN EMERGENCY_PROCESS ep
                ON ep.id = t.id_emergency_process
            LEFT JOIN EMERGENCY e
                ON e.id = ep.id_emergency
            LEFT JOIN PATIENT p
                ON p.id = COALESCE(a.id_patient, e.id_patient)
            JOIN TREATMENT_COMPONENT tc
                ON tc.id = td.id_treatment_component
            ORDER BY lr.${ConstDbLaboratory.COL_LAB_ID} DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, null)

        if (cursor.moveToFirst()) {
            do {
                val resultId = cursor.getInt(0)
                val recomendations = getRecomendationsByResultId(resultId)

                results.add(
                    LaboratoryResultDetail(
                        id = resultId,
                        idTreatmentDetails = cursor.getInt(1),
                        value = cursor.getString(2),
                        status = cursor.getString(3),
                        treatmentDescription = cursor.getString(4) ?: "N/A",
                        patientName = cursor.getString(5) ?: "N/A",
                        patientDocument = cursor.getString(6) ?: "N/A",
                        recomendations = recomendations
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()

        return results
    }


    // OPERACIONES SOBRE LABORATORY_RECOMENDATION

    /**
     * Inserta una nueva recomendación.
     */
    fun insertRecomendation(recomendation: LaboratoryRecomendation): Long {
        val db = dbHelper.writableDatabase

        val normalizedText = recomendation.recomendation
            .trim()
            .uppercase()
            .take(ConstDbLaboratory.MAX_RECOMENDATION_LENGTH)

        val values = ContentValues().apply {
            put(ConstDbLaboratory.COL_REC_LAB_RESULT, recomendation.idLaboratoryResult)
            put(ConstDbLaboratory.COL_REC_TEXT, normalizedText)
        }

        return db.insert(ConstDbLaboratory.TABLE_LAB_RECOMENDATION, null, values)
    }

    /**
     * Actualiza el texto de una recomendación existente.
     */
    fun updateRecomendation(id: Int, newText: String): Int {
        val db = dbHelper.writableDatabase

        val normalizedText = newText
            .trim()
            .uppercase()
            .take(ConstDbLaboratory.MAX_RECOMENDATION_LENGTH)

        val values = ContentValues().apply {
            put(ConstDbLaboratory.COL_REC_TEXT, normalizedText)
        }

        return db.update(
            ConstDbLaboratory.TABLE_LAB_RECOMENDATION,
            values,
            "${ConstDbLaboratory.COL_REC_ID} = ?",
            arrayOf(id.toString())
        )
    }

    /**
     * Obtiene todas las recomendaciones de un resultado de laboratorio.
     */
    fun getRecomendationsByResultId(resultId: Int): List<LaboratoryRecomendation> {
        val db = dbHelper.readableDatabase
        val recomendations = mutableListOf<LaboratoryRecomendation>()

        val cursor = db.query(
            ConstDbLaboratory.TABLE_LAB_RECOMENDATION,
            null,
            "${ConstDbLaboratory.COL_REC_LAB_RESULT} = ?",
            arrayOf(resultId.toString()),
            null,
            null,
            "${ConstDbLaboratory.COL_REC_ID} ASC"
        )

        if (cursor.moveToFirst()) {
            do {
                recomendations.add(cursorToLaboratoryRecomendation(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()

        return recomendations
    }

    /**
     * Elimina físicamente una recomendación.
     */
    fun deleteRecomendation(id: Int): Int {
        val db = dbHelper.writableDatabase

        return db.delete(
            ConstDbLaboratory.TABLE_LAB_RECOMENDATION,
            "${ConstDbLaboratory.COL_REC_ID} = ?",
            arrayOf(id.toString())
        )
    }


    // MÉTODOS AUXILIARES


    /**
     * Convierte un Cursor a LaboratoryResult.
     */
    private fun cursorToLaboratoryResult(cursor: Cursor): LaboratoryResult {
        return LaboratoryResult(
            id = cursor.getInt(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_LAB_ID)),
            idTreatmentDetails = cursor.getInt(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_LAB_TREATMENT_DETAIL)),
            value = cursor.getString(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_LAB_VALUE)),
            status = cursor.getString(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_LAB_STATUS))
        )
    }

    /**
     * Convierte un Cursor a LaboratoryRecomendation.
     */
    private fun cursorToLaboratoryRecomendation(cursor: Cursor): LaboratoryRecomendation {
        return LaboratoryRecomendation(
            id = cursor.getInt(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_REC_ID)),
            idLaboratoryResult = cursor.getInt(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_REC_LAB_RESULT)),
            recomendation = cursor.getString(cursor.getColumnIndexOrThrow(ConstDbLaboratory.COL_REC_TEXT))
        )
    }


    // MÉTODOS DE SOPORTE PARA TABLAS RELACIONADAS

    /**
     * Obtiene todos los detalles de tratamiento de tipo laboratorio.
     */
    fun getAllTreatmentDetails(): List<TreatmentDetailDTO> {
        val db = dbHelper.readableDatabase
        val details = mutableListOf<TreatmentDetailDTO>()

        val query = """
            SELECT id, id_treatment, description, is_laboratory
            FROM TREATMENT_DETAILS
            WHERE is_laboratory = 'YES'
            ORDER BY id DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, null)

        if (cursor.moveToFirst()) {
            do {
                details.add(
                    TreatmentDetailDTO(
                        id = cursor.getInt(0),
                        idAppointmentEmergency = cursor.getInt(1), // Nota: esto es id_treatment
                        description = cursor.getString(2),
                        isLaboratory = cursor.getString(3)
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()

        return details
    }

    /**
     * Obtiene un detalle de tratamiento por ID.
     */
    fun getTreatmentDetailById(id: Int): TreatmentDetailDTO? {
        val db = dbHelper.readableDatabase
        var detail: TreatmentDetailDTO? = null

        val query = """
            SELECT id, id_treatment, description, is_laboratory
            FROM TREATMENT_DETAILS
            WHERE id = ?
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(id.toString()))

        if (cursor.moveToFirst()) {
            detail = TreatmentDetailDTO(
                id = cursor.getInt(0),
                idAppointmentEmergency = cursor.getInt(1),
                description = cursor.getString(2),
                isLaboratory = cursor.getString(3)
            )
        }
        cursor.close()

        return detail
    }

    /**
     * Obtiene todos los pacientes.
     */
    fun getAllPatients(): List<PatientDTO> {
        val db = dbHelper.readableDatabase
        val patients = mutableListOf<PatientDTO>()

        val query = """
            SELECT id, first_name, last_name, document, document_type
            FROM PATIENT
            ORDER BY id DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, null)

        if (cursor.moveToFirst()) {
            do {
                patients.add(
                    PatientDTO(
                        id = cursor.getInt(0),
                        firstName = cursor.getString(1),
                        lastName = cursor.getString(2),
                        document = cursor.getString(3),
                        documentType = cursor.getString(4)
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()

        return patients
    }

    /**
     * Obtiene un paciente por documento.
     */
    fun getPatientByDocument(document: String): PatientDTO? {
        val db = dbHelper.readableDatabase
        var patient: PatientDTO? = null

        val query = """
            SELECT id, first_name, last_name, document, document_type
            FROM PATIENT
            WHERE document = ?
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(document))

        if (cursor.moveToFirst()) {
            patient = PatientDTO(
                id = cursor.getInt(0),
                firstName = cursor.getString(1),
                lastName = cursor.getString(2),
                document = cursor.getString(3),
                documentType = cursor.getString(4)
            )
        }
        cursor.close()

        return patient
    }

    /**
     * Obtiene citas/emergencias asociadas a un paciente.
     */
    fun getAttentionsByPatient(patientId: Int): List<AttentionDTO> {
        val db = dbHelper.readableDatabase
        val results = mutableListOf<AttentionDTO>()

        // Consultar citas (APPOINTMENT)
        val queryAppointment = """
            SELECT id, id_patient, status, date
            FROM APPOINTMENT
            WHERE id_patient = ?
            ORDER BY date DESC
        """.trimIndent()

        val cursorAppointment = db.rawQuery(queryAppointment, arrayOf(patientId.toString()))

        if (cursorAppointment.moveToFirst()) {
            do {
                results.add(
                    AttentionDTO(
                        id = cursorAppointment.getInt(0),
                        idPatient = cursorAppointment.getInt(1),
                        type = "APPOINTMENT",
                        status = cursorAppointment.getString(2),
                        date = cursorAppointment.getString(3)
                    )
                )
            } while (cursorAppointment.moveToNext())
        }
        cursorAppointment.close()

        // Consultar emergencias (EMERGENCY)
        val queryEmergency = """
            SELECT e.id, e.id_patient, ep.status, e.date
            FROM EMERGENCY e
            JOIN EMERGENCY_PROCESS ep ON ep.id_emergency = e.id
            WHERE e.id_patient = ?
            ORDER BY e.date DESC
        """.trimIndent()

        val cursorEmergency = db.rawQuery(queryEmergency, arrayOf(patientId.toString()))

        if (cursorEmergency.moveToFirst()) {
            do {
                results.add(
                    AttentionDTO(
                        id = cursorEmergency.getInt(0),
                        idPatient = cursorEmergency.getInt(1),
                        type = "EMERGENCY",
                        status = cursorEmergency.getString(2),
                        date = cursorEmergency.getString(3)
                    )
                )
            } while (cursorEmergency.moveToNext())
        }
        cursorEmergency.close()

        return results
    }

    /**
     * Obtiene una cita/emergencia por ID.
     */
    fun getAttentionById(id: Int): AttentionDTO? {
        val db = dbHelper.readableDatabase

        // Intentar buscar en APPOINTMENT
        val queryAppointment = """
            SELECT id, id_patient, status, date
            FROM APPOINTMENT
            WHERE id = ?
        """.trimIndent()

        val cursorAppointment = db.rawQuery(queryAppointment, arrayOf(id.toString()))

        if (cursorAppointment.moveToFirst()) {
            val appointment = AttentionDTO(
                id = cursorAppointment.getInt(0),
                idPatient = cursorAppointment.getInt(1),
                type = "APPOINTMENT",
                status = cursorAppointment.getString(2),
                date = cursorAppointment.getString(3)
            )
            cursorAppointment.close()
            return appointment
        }
        cursorAppointment.close()

        // Si no se encontró en APPOINTMENT, buscar en EMERGENCY
        val queryEmergency = """
            SELECT e.id, e.id_patient, ep.status, e.date
            FROM EMERGENCY e
            JOIN EMERGENCY_PROCESS ep ON ep.id_emergency = e.id
            WHERE e.id = ?
        """.trimIndent()

        val cursorEmergency = db.rawQuery(queryEmergency, arrayOf(id.toString()))

        if (cursorEmergency.moveToFirst()) {
            val emergency = AttentionDTO(
                id = cursorEmergency.getInt(0),
                idPatient = cursorEmergency.getInt(1),
                type = "EMERGENCY",
                status = cursorEmergency.getString(2),
                date = cursorEmergency.getString(3)
            )
            cursorEmergency.close()
            return emergency
        }
        cursorEmergency.close()

        return null
    }

    /**
     * Obtiene detalles de tratamiento de laboratorio por cita/emergencia.
     */
    fun getTreatmentDetailsByAttention(attentionId: Int): List<TreatmentDetailDTO> {
        val db = dbHelper.readableDatabase
        val details = mutableListOf<TreatmentDetailDTO>()

        val query = """
            SELECT td.id, td.id_treatment, tc.name as description, td.is_laboratory
            FROM TREATMENT_DETAILS td
            JOIN TREATMENT t ON t.id = td.id_treatment
            JOIN TREATMENT_COMPONENT tc ON tc.id = td.id_treatment_component
            LEFT JOIN APPOINTMENT a ON a.id = t.id_appointment
            LEFT JOIN EMERGENCY_PROCESS ep ON ep.id = t.id_emergency_process
            LEFT JOIN EMERGENCY e ON e.id = ep.id_emergency
            WHERE (a.id = ? OR e.id = ?)
            AND td.is_laboratory = 'YES'
            ORDER BY td.id DESC
        """.trimIndent()

        val cursor = db.rawQuery(
            query,
            arrayOf(attentionId.toString(), attentionId.toString())
        )

        if (cursor.moveToFirst()) {
            do {
                details.add(
                    TreatmentDetailDTO(
                        id = cursor.getInt(0),
                        idAppointmentEmergency = cursor.getInt(1),
                        description = cursor.getString(2),
                        isLaboratory = cursor.getString(3)
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()

        return details
    }

    /**
     * Cierra la conexión a la base de datos.
     */
    fun close() {
        dbHelper.close()
    }
}