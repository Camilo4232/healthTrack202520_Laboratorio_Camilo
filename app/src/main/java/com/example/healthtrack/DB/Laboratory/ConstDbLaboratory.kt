package com.example.healthtrack.DB.Laboratory

/**
 * Constantes oficiales del Módulo de Laboratorio
 */
class ConstDbLaboratory {
    companion object {

        // TABLAS LABORATORIO

        // LABORATORY_RESULT
        const val TABLE_LAB_RESULT = "LABORATORY_RESULT"
        const val COL_LAB_ID = "id"
        const val COL_LAB_TREATMENT_DETAIL = "id_treatment_details"
        const val COL_LAB_VALUE = "value"
        const val COL_LAB_STATUS = "status"

        const val CREATE_TABLE_LAB_RESULT = """
            CREATE TABLE $TABLE_LAB_RESULT (
                $COL_LAB_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LAB_TREATMENT_DETAIL INTEGER NOT NULL,
                $COL_LAB_VALUE TEXT(50) NOT NULL,
                $COL_LAB_STATUS TEXT(10) NOT NULL DEFAULT 'ACTIVE',
                CHECK ($COL_LAB_STATUS IN ('ACTIVE', 'INACTIVE'))
            )
        """

        const val CREATE_INDEX_LAB_RESULT_TREATMENT = """
            CREATE INDEX idx_lab_result_treatment
            ON $TABLE_LAB_RESULT($COL_LAB_TREATMENT_DETAIL)
        """

        const val CREATE_INDEX_LAB_RESULT_STATUS = """
            CREATE INDEX idx_lab_result_status
            ON $TABLE_LAB_RESULT($COL_LAB_STATUS)
        """


        // LABORATORY_RECOMENDATION
        const val TABLE_LAB_RECOMENDATION = "LABORATORY_RECOMENDATION"
        const val COL_REC_ID = "id"
        const val COL_REC_LAB_RESULT = "id_laboratory_result"
        const val COL_REC_TEXT = "recomendation"

        const val CREATE_TABLE_LAB_RECOMENDATION = """
            CREATE TABLE $TABLE_LAB_RECOMENDATION (
                $COL_REC_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_REC_LAB_RESULT INTEGER NOT NULL,
                $COL_REC_TEXT TEXT(100) NOT NULL,
                FOREIGN KEY ($COL_REC_LAB_RESULT)
                    REFERENCES $TABLE_LAB_RESULT($COL_LAB_ID)
            )
        """

        const val CREATE_INDEX_LAB_RECOM_RESULT = """
            CREATE INDEX idx_lab_recom_result
            ON $TABLE_LAB_RECOMENDATION($COL_REC_LAB_RESULT)
        """


        // CONSTANTES GENERALES

        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_INACTIVE = "INACTIVE"

        const val MAX_VALUE_LENGTH = 50
        const val MAX_RECOMENDATION_LENGTH = 100
    }
}