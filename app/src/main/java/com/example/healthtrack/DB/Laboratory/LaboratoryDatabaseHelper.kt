package com.example.healthtrack.DB.Laboratory

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.healthtrack.DB.Util.ConstDb

/**
 * DatabaseHelper del Módulo de Laboratorio
 */
class LaboratoryDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, ConstDb.DATA_BASE_NAME, null, ConstDb.DATA_BASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase?) {
        db?.let {

            // CREAR TABLAS DEL MÓDULO DE LABORATORIO
            it.execSQL(ConstDbLaboratory.CREATE_TABLE_LAB_RESULT)
            it.execSQL(ConstDbLaboratory.CREATE_TABLE_LAB_RECOMENDATION)

            // CREAR ÍNDICES
            it.execSQL(ConstDbLaboratory.CREATE_INDEX_LAB_RESULT_TREATMENT)
            it.execSQL(ConstDbLaboratory.CREATE_INDEX_LAB_RESULT_STATUS)
            it.execSQL(ConstDbLaboratory.CREATE_INDEX_LAB_RECOM_RESULT)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.let {

            // ELIMINAR TABLAS PROPIAS DEL MÓDULO
            it.execSQL("DROP TABLE IF EXISTS ${ConstDbLaboratory.TABLE_LAB_RECOMENDATION}")
            it.execSQL("DROP TABLE IF EXISTS ${ConstDbLaboratory.TABLE_LAB_RESULT}")

            onCreate(it)
        }
    }

    override fun onConfigure(db: SQLiteDatabase?) {
        super.onConfigure(db)
        db?.setForeignKeyConstraintsEnabled(true)
    }
}