package com.example.healthtrack.DB.Util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DbHelper(context : Context) :
    SQLiteOpenHelper(context, ConstDb.DATA_BASE_NAME,null,ConstDb.DATA_BASE_VERSION) {
    override fun onCreate(p0: SQLiteDatabase?) {
        if (p0!=null) {
            //Todo
        }
    }

    override fun onUpgrade(
        p0: SQLiteDatabase?,
        p1: Int,
        p2: Int
    ) {
        if (p0!=null) {
            //Todo
        }
    }

}