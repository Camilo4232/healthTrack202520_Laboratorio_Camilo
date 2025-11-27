package com.example.healthtrack.UI.Laboratory

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.ViewModel.Laboratory.LaboratoryViewModel

/**
 * Activity para búsqueda de paciente y selección de atención
 */
class LaboratoryRegisterActivity : AppCompatActivity() {

    private lateinit var viewModel: LaboratoryViewModel


    private lateinit var txtPatientDocument: EditText
    private lateinit var btnSearchPatient: Button
    private lateinit var txtPatientInfo: TextView


    private lateinit var layoutAttentions: LinearLayout
    private lateinit var recyclerAttentions: RecyclerView
    private lateinit var attentionAdapter: AttentionAdapter

    private lateinit var progressBar: ProgressBar

    private var selectedPatientId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laboratory_register)

        // Configurar ActionBar
        supportActionBar?.title = getString(R.string.laboratory_register_title)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Inicializar ViewModel
        viewModel = ViewModelProvider(this)[LaboratoryViewModel::class.java]

        // Inicializar vistas
        initViews()

        // Configurar RecyclerViews
        setupRecyclerViews()

        // Observar cambios
        observeViewModel()
    }

    private fun initViews() {
        // Paso 1
        txtPatientDocument = findViewById(R.id.txtPatientDocument)
        btnSearchPatient = findViewById(R.id.btnSearchPatient)
        txtPatientInfo = findViewById(R.id.txtPatientInfo)

        // Paso 2
        layoutAttentions = findViewById(R.id.layoutAppointments)
        recyclerAttentions = findViewById(R.id.recyclerAppointments)

        progressBar = findViewById(R.id.progressBar)

        // Configurar listeners
        btnSearchPatient.setOnClickListener {
            searchPatient()
        }
    }

    private fun setupRecyclerViews() {
        // RecyclerView de atenciones
        recyclerAttentions.layoutManager = LinearLayoutManager(this)
        attentionAdapter = AttentionAdapter(emptyList()) { attention ->
            // Al hacer click en una atención, abrir pantalla de historial
            openAttentionHistory(attention.id)
        }
        recyclerAttentions.adapter = attentionAdapter
    }

    private fun observeViewModel() {
        // Observar paciente seleccionado
        viewModel.selectedPatient.observe(this) { patient ->
            if (patient != null) {
                selectedPatientId = patient.id
                txtPatientInfo.text = "${patient.firstName} ${patient.lastName} - DNI: ${patient.document}"
                txtPatientInfo.visibility = View.VISIBLE

                // Cargar atenciones del paciente
                viewModel.loadAttentionsByPatient(patient.id)
            } else {
                txtPatientInfo.visibility = View.GONE
                hideStep2()
            }
        }

        // Observar atenciones disponibles
        viewModel.attentions.observe(this) { attentions ->
            if (attentions.isNotEmpty()) {
                attentionAdapter.updateData(attentions)
                showStep2()
            } else {
                hideStep2()
            }
        }

        // Observar estado de carga
        viewModel.loading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            btnSearchPatient.isEnabled = !isLoading
        }
    }

    private fun searchPatient() {
        val document = txtPatientDocument.text.toString().trim()

        if (document.isEmpty()) {
            txtPatientDocument.error = "Ingrese un documento"
            txtPatientDocument.requestFocus()
            return
        }

        // Limpiar pasos siguientes
        hideStep2()

        viewModel.searchPatientByDocument(document)
    }

    private fun openAttentionHistory(attentionId: Int) {
        // Abrir nueva activity para ver el historial completo
        val intent = Intent(this, LaboratoryAttentionHistoryActivity::class.java)
        intent.putExtra("ATTENTION_ID", attentionId)
        startActivity(intent)
    }

    private fun showStep2() {
        layoutAttentions.visibility = View.VISIBLE
    }

    private fun hideStep2() {
        layoutAttentions.visibility = View.GONE
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
