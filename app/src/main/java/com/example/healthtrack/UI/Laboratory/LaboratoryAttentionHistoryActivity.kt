package com.example.healthtrack.UI.Laboratory

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.Model.Laboratory.TreatmentWithResultsDTO
import com.example.healthtrack.ViewModel.Laboratory.LaboratoryViewModel
import android.widget.Button

/**
 * Activity para ver el historial completo de laboratorio de una atención
 */
class LaboratoryAttentionHistoryActivity : AppCompatActivity() {

    private lateinit var viewModel: LaboratoryViewModel
    private lateinit var txtAttentionInfo: TextView
    private lateinit var recyclerTreatments: RecyclerView
    private lateinit var treatmentAdapter: TreatmentDetailAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var btnAddResult: Button

    private var attentionId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laboratory_attention_history)

        // Configurar ActionBar
        supportActionBar?.title = "Historial de Laboratorio"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Obtener ID de la atención (soporta ambos nombres por retrocompatibilidad)
        attentionId = intent.getIntExtra("ATTENTION_ID", 0)
        if (attentionId == 0) {
            attentionId = intent.getIntExtra("APPOINTMENT_ID", 0) // Fallback
        }
        if (attentionId == 0) {
            Toast.makeText(this, "Error: Atención no válida", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Inicializar ViewModel
        viewModel = ViewModelProvider(this)[LaboratoryViewModel::class.java]

        // Inicializar vistas
        initViews()

        // Configurar RecyclerView
        setupRecyclerView()

        // Cargar datos
        loadAttentionHistory()
    }

    private fun initViews() {
        txtAttentionInfo = findViewById(R.id.txtAttentionInfo)
        recyclerTreatments = findViewById(R.id.recyclerTreatments)
        progressBar = findViewById(R.id.progressBar)
        btnAddResult = findViewById(R.id.btnAddResult)

        btnAddResult.setOnClickListener {
            // Abrir actividad para registrar nuevo resultado
            val intent = Intent(this, LaboratoryRegisterResultActivity::class.java)
            intent.putExtra("ATTENTION_ID", attentionId)
            startActivity(intent)
        }
    }

    private fun setupRecyclerView() {
        recyclerTreatments.layoutManager = LinearLayoutManager(this)
        treatmentAdapter = TreatmentDetailAdapter(emptyList())
        recyclerTreatments.adapter = treatmentAdapter
    }

    private fun loadAttentionHistory() {
        progressBar.visibility = View.VISIBLE

        // Cargar info de la atención
        val attention = viewModel.getAttentionById(attentionId)
        attention?.let {
            val tipo = if (it.type == "APPOINTMENT") "CITA" else "EMERGENCIA"
            val estado = when (it.status) {
                "PENDING" -> "PENDIENTE"
                "IN_PROGRESS" -> "EN PROGRESO"
                "COMPLETED" -> "FINALIZADA"
                else -> it.status
            }
            txtAttentionInfo.text = "$tipo - $estado\nFecha: ${it.date}"
        }

        // Cargar tratamientos con resultados
        val treatments = viewModel.getTreatmentsByAttention(attentionId)
        val treatmentsWithResults = mutableListOf<TreatmentWithResultsDTO>()

        for (treatment in treatments) {
            val results = viewModel.getResultsByTreatment(treatment.id)
            treatmentsWithResults.add(TreatmentWithResultsDTO(treatment, results))
        }

        treatmentAdapter.updateData(treatmentsWithResults)
        progressBar.visibility = View.GONE

        if (treatmentsWithResults.isEmpty()) {
            Toast.makeText(this, "No hay tratamientos de laboratorio para esta atención", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        // Recargar datos al volver
        loadAttentionHistory()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
