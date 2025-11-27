package com.example.healthtrack.UI.Util

import android.content.Intent
import android.database.Cursor
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.healthtrack.DB.Util.DbHelper
import com.example.healthtrack.Model.Util.UserLogin
import com.example.healthtrack.R

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        //Link layout
        val txtUser = findViewById<EditText>(R.id.txtUsername)
        val txtPassword = findViewById<EditText>(R.id.txtPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        //Click Login Button
        btnLogin.setOnClickListener {
            when {
                txtUser.text.toString().trim().isEmpty() -> {
                    Toast.makeText(this, "Please enter your user name", Toast.LENGTH_SHORT).show()
                }

                txtPassword.text.toString().trim().isEmpty() -> {
                    Toast.makeText(this, "Please enter your password", Toast.LENGTH_SHORT).show()
                }

                else -> {
                    //Temp solution
                    var result = tempSolution(txtUser.text.toString().trim().uppercase(),txtPassword.text.toString().trim().uppercase())
                    if (result.isValid) {
                        var intent = Intent(this, BeginLayout::class.java).apply {
                            putExtra("ROLE",result.role)
                            putExtra("ID_PATIENT",result.idPatient)
                            putExtra("ID_DOCTOR",result.idDoctor)
                        }
                        startActivity(intent)
                        finish()
                    }
                    else {
                        Toast.makeText(
                            this,
                            "User and password doesn't match, please try again",
                            Toast.LENGTH_SHORT
                        ).show()

                    }
                    //End temp solution

                    /* Ok Solution, validate from data base
                    var result = validateUser(txtUser.text.toString().trim().uppercase(),txtPassword.text.toString().trim().uppercase())
                    if (result.isValid) {
                        var intent = Intent(this, BeginLayout::class.java).apply {
                            putExtra("ROLE",result.role)
                            putExtra("ID_PATIENT",result.idPatient)
                            putExtra("ID_DOCTOR",result.idDoctor)
                        }
                        startActivity(intent)
                        finish()
                    }
                    else{
                        Toast.makeText(this, "User and password doesn't match, please try again", Toast.LENGTH_SHORT).show()
                    }*/

                }
            }
        }
    }

    //Temp solutions while implements User class
    fun tempSolution(username: String, password: String): UserLogin  {
        var result = UserLogin(isValid = false, message = "ERROR")//Default Values
        if(username.equals("ADMINISTRATOR") && password.equals("ADM1N1$")){
            result = UserLogin(
                isValid = true,
                role = "ADMINISTRATOR",//Role name
                idPatient = 1,//Id_patient
                idDoctor = null,//Id_doctor
                message = "OK"//Default Message
            )
        }
        return result
    }

    //Validate user and password from data base, using when class user is implemented
    fun validateUser(username: String, password: String): UserLogin {
        val dbHelper = DbHelper(this)
        val db = dbHelper.readableDatabase
        var cursor: Cursor? = null
        var result = UserLogin(isValid = false, message = "ERROR")//Default Values

        try {
            //Search user
            val query = """
                SELECT UT.TYPE AS role, U.id_patient, U.id_doctor 
                FROM USER U JOIN USER_TYPE UT ON U.ID_USER_TYPE = UT.ID
                 AND U.username = ? AND U.password = ? AND U.STATUS LIKE 'ACTIVE'
            """
            cursor = db.rawQuery(query, arrayOf(username, password))

            if (cursor.moveToFirst()) {
                val role = cursor.getString(0)
                val idPatient = if (!cursor.isNull(1)) cursor.getInt(1) else null
                val idDoctor = if (!cursor.isNull(2)) cursor.getInt(2) else null

                //Success
                result = UserLogin(
                    isValid = true,
                    role = role,//Role name
                    idPatient = idPatient,//Id_patient
                    idDoctor = idDoctor,//Id_doctor
                    message = "OK"//Default Message
                )
            }
        }
        catch (e: Exception){
            Toast.makeText(this, e.message, Toast.LENGTH_SHORT).show()
        }
        finally {
            cursor?.close()
            db.close()
        }
        return result
    }
}