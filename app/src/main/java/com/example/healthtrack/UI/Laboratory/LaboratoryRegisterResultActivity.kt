package com.example.healthtrack.UI.Laboratory

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.healthtrack.R
import com.example.healthtrack.DB.Laboratory.ConstDbLaboratory
import com.example.healthtrack.Model.Laboratory.LaboratoryResult
import com.example.healthtrack.Model.Laboratory.TreatmentDetailDTO
import com.example.healthtrack.ViewModel.Laboratory.LaboratoryViewModel

/**
 * Activity de registrar un nuevo resultado de laboratorio
 */
class LaboratoryRegisterResultActivity : AppCompatActivity() {

    private lateinit var viewModel: LaboratoryViewModel
    private lateinit var txtInfo: TextView
    private lateinit var spinnerTreatment: Spinner
    private lateinit var txtResultValue: EditText
    private lateinit var btnRegister: Button
    private lateinit var progressBar: ProgressBar

    private var attentionId: Int = 0
    private var selectedTreatmentId: Int = 0
    private val treatmentsList = mutableListOf<TreatmentDetailDTO>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laboratory_register_result)

        // Configurar ActionBar
        supportActionBar?.title = "Registrar Nuevo Resultado"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Obtener ID de la atención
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

        // Observar cambios
        observeViewModel()

        // Cargar tratamientos sin resultado
        loadAvailableTreatments()
    }

    private fun initViews() {
        txtInfo = findViewById(R.id.txtInfo)
        spinnerTreatment = findViewById(R.id.spinnerTreatment)
        txtResultValue = findViewById(R.id.txtResultValue)
        btnRegister = findViewById(R.id.btnRegister)
        progressBar = findViewById(R.id.progressBar)

        btnRegister.setOnClickListener {
            registerResult()
        }
    }

    private fun observeViewModel() {
        viewModel.loading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            btnRegister.isEnabled = !isLoading
        }

        viewModel.operationResult.observe(this) { result ->
            result?.let {
                it.onSuccess { message ->
                    Toast.makeText(this, "Resultado registrado exitosamente", Toast.LENGTH_SHORT).show()
                    finish()
                }
                it.onFailure { error ->
                    Toast.makeText(this, error.message ?: "Error al registrar", Toast.LENGTH_SHORT).show()
                }
                viewModel.clearOperationResult()
            }
        }
    }

    private fun loadAvailableTreatments() {
        progressBar.visibility = View.VISIBLE

        // Cargar tratamientos SIN resultado
        val availableTreatments = viewModel.getTreatmentsWithoutResults(attentionId)

        if (availableTreatments.isNotEmpty()) {
            treatmentsList.clear()
            treatmentsList.addAll(availableTreatments)
            setupSpinner()
            txtInfo.text = "Selecciona el examen y registra el resultado"
        } else {
            txtInfo.text = "Todos los exámenes de esta atención ya tienen resultados registrados"
            spinnerTreatment.isEnabled = false
            txtResultValue.isEnabled = false
            btnRegister.isEnabled = false
        }

        progressBar.visibility = View.GONE
    }

    private fun setupSpinner() {
        val treatmentNames = treatmentsList.map { it.description }
        val adapter = ArrayAdapter(this, R.layout.spinner_item_custom, treatmentNames)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item_custom)
        spinnerTreatment.adapter = adapter

        spinnerTreatment.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedTreatmentId = treatmentsList[position].id
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedTreatmentId = 0
            }
        }
    }

    private fun registerResult() {
        val resultValue = txtResultValue.text.toString().trim()

        if (selectedTreatmentId == 0) {
            Toast.makeText(this, "Seleccione un examen", Toast.LENGTH_SHORT).show()
            return
        }

        if (resultValue.isEmpty()) {
            txtResultValue.error = "Ingrese un valor"
            txtResultValue.requestFocus()
            return
        }

        if (resultValue.length > ConstDbLaboratory.MAX_VALUE_LENGTH) {
            txtResultValue.error = "El valor no puede superar ${ConstDbLaboratory.MAX_VALUE_LENGTH} caracteres"
            txtResultValue.requestFocus()
            return
        }

        val laboratoryResult = LaboratoryResult(
            idTreatmentDetails = selectedTreatmentId,
            value = resultValue,
            status = ConstDbLaboratory.STATUS_ACTIVE
        )

        viewModel.registerLaboratoryResult(laboratoryResult)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
