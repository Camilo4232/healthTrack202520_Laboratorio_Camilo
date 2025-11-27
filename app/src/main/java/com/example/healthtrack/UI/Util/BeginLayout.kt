package com.example.healthtrack.UI.Util

import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.healthtrack.Model.Util.ToolbarManager
import com.example.healthtrack.R

class BeginLayout : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {

        var role: String? = null
        var idPatient: Int? = null
        var idDoctor: Int? = null

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_begin_layout)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Intent Data
        role = intent.getStringExtra("ROLE")
        idPatient = intent.getIntExtra("ID_PATIENT", -1)
        idDoctor = intent.getIntExtra("ID_DOCTOR", -1)

        if(role!=null) {
            var txtRole = findViewById<TextView>(R.id.txtRoleName)
            txtRole.text = "Welcome ${role}"
        }

        // Toolbar configuration with menu and parameters
        ToolbarManager.setup(
            activity = this,
            toolbarId = R.id.topAppBarBegin,
            title = "Begin",
            role = role,
            idPatient = idPatient,
            idDoctor = idDoctor
        )

    }
}