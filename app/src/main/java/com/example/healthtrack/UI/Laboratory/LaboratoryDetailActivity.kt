package com.example.healthtrack.UI.Laboratory

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.DB.Laboratory.ConstDbLaboratory
import com.example.healthtrack.Model.Laboratory.LaboratoryRecomendation
import com.example.healthtrack.ViewModel.Laboratory.LaboratoryViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textview.MaterialTextView

/**
 * Activity para ver el resultado de lab permite CRUD
 */
class LaboratoryDetailActivity : AppCompatActivity() {

    private lateinit var viewModel: LaboratoryViewModel
    private lateinit var tvDate: MaterialTextView
    private lateinit var tvTreatment: MaterialTextView
    private lateinit var tvValue: MaterialTextView
    private lateinit var chipStatus: Chip
    private lateinit var recyclerRecomendations: RecyclerView
    private lateinit var tvNoRecomendations: MaterialTextView
    private lateinit var btnAddRecomendation: MaterialButton
    private lateinit var btnEdit: MaterialButton
    private lateinit var btnInactivate: MaterialButton
    private lateinit var progressBar: CircularProgressIndicator
    private lateinit var adapter: RecomendationAdapter

    private var resultId: Int = 0

    // Usar las constantes oficiales del módulo
    private var currentStatus: String = ConstDbLaboratory.STATUS_ACTIVE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laboratory_detail)

        // Configurar ActionBar
        supportActionBar?.title = getString(R.string.laboratory_detail_title)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Obtener ID del resultado
        resultId = intent.getIntExtra("RESULT_ID", 0)
        if (resultId == 0) {
            Toast.makeText(this, getString(R.string.lab_msg_error_generic), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Inicializar ViewModel
        viewModel = ViewModelProvider(this)[LaboratoryViewModel::class.java]

        // Inicializar vistas
        initViews()

        // Configurar RecyclerView
        setupRecyclerView()

        // Observar cambios
        observeViewModel()

        // Cargar datos
        viewModel.loadResultById(resultId)
        viewModel.loadRecomendations(resultId)
    }

    private fun initViews() {
        tvDate = findViewById(R.id.tvDate)
        tvTreatment = findViewById(R.id.tvTreatment)
        tvValue = findViewById(R.id.tvValue)
        chipStatus = findViewById(R.id.chipStatus)
        recyclerRecomendations = findViewById(R.id.recyclerRecomendations)
        tvNoRecomendations = findViewById(R.id.tvNoRecomendations)
        btnAddRecomendation = findViewById(R.id.btnAddRecomendation)
        btnEdit = findViewById(R.id.btnEdit)
        btnInactivate = findViewById(R.id.btnInactivate)
        progressBar = findViewById(R.id.progressBar)

        // Configurar botones
        btnAddRecomendation.setOnClickListener {
            showAddRecomendationDialog()
        }

        btnEdit.setOnClickListener {
            showEditDialog()
        }

        btnInactivate.setOnClickListener {
            showInactivateConfirmation()
        }
    }

    private fun setupRecyclerView() {
        recyclerRecomendations.layoutManager = LinearLayoutManager(this)
        adapter = RecomendationAdapter(emptyList())
        recyclerRecomendations.adapter = adapter
    }

    private fun observeViewModel() {
        // Observar resultado actual
        viewModel.currentResult.observe(this) { result ->
            result?.let {
                currentStatus = it.status
                tvTreatment.text =
                    "${getString(R.string.lab_detail_treatment)} ID ${it.idTreatmentDetails}"
                tvValue.text =
                    "${getString(R.string.lab_detail_value)} ${it.value}"

                // Configurar chip de estado
                val isActive = it.status == ConstDbLaboratory.STATUS_ACTIVE
                chipStatus.text = if (isActive)
                    getString(R.string.lab_status_active)
                else
                    getString(R.string.lab_status_inactive)

                chipStatus.setChipBackgroundColorResource(
                    if (isActive) R.color.colorAccent else R.color.colorTextPrimary
                )

                // Deshabilitar botones si está inactivo
                if (it.status == ConstDbLaboratory.STATUS_INACTIVE) {
                    btnEdit.isEnabled = false
                    btnInactivate.isEnabled = false
                    btnAddRecomendation.isEnabled = false
                }
            }
        }

        // Observar recomendaciones
        viewModel.recomendations.observe(this) { recomendations ->
            if (recomendations.isNotEmpty()) {
                recyclerRecomendations.visibility = View.VISIBLE
                tvNoRecomendations.visibility = View.GONE
                adapter.updateData(recomendations)
            } else {
                recyclerRecomendations.visibility = View.GONE
                tvNoRecomendations.visibility = View.VISIBLE
            }
        }

        // Observar estado de carga
        viewModel.loading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        // Observar resultados de operaciones
        viewModel.operationResult.observe(this) { result ->
            result?.let {
                it.onSuccess { message ->
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    // Si se inactivó, cerrar la actividad
                    if (currentStatus == ConstDbLaboratory.STATUS_INACTIVE) {
                        finish()
                    }
                }
                it.onFailure { error ->
                    Toast.makeText(
                        this,
                        error.message ?: getString(R.string.lab_msg_error_generic),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                viewModel.clearOperationResult()
            }
        }
    }

    private fun showAddRecomendationDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_recomendation, null)
        val etRecomendation = dialogView.findViewById<TextInputEditText>(R.id.etRecomendation)

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.lab_recomendations_title))
            .setView(dialogView)
            .setPositiveButton(getString(R.string.lab_btn_confirm)) { _, _ ->
                val text = etRecomendation.text.toString().trim()

                if (text.isEmpty()) {
                    Toast.makeText(
                        this,
                        getString(R.string.lab_val_empty_recomendation),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (text.length > ConstDbLaboratory.MAX_RECOMENDATION_LENGTH) {
                    Toast.makeText(
                        this,
                        getString(R.string.lab_val_max_length_recomendation),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                val recomendation = LaboratoryRecomendation(
                    idLaboratoryResult = resultId,
                    recomendation = text
                )
                viewModel.registerRecomendation(recomendation)
            }
            .setNegativeButton(getString(R.string.lab_btn_cancel), null)
            .show()
    }

    private fun showEditDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_result, null)
        val etValue = dialogView.findViewById<TextInputEditText>(R.id.etValue)

        // Pre-llenar con el valor actual
        etValue.setText(
            tvValue.text.toString().replace("${getString(R.string.lab_detail_value)} ", "")
        )

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.lab_btn_edit))
            .setView(dialogView)
            .setPositiveButton(getString(R.string.lab_btn_confirm)) { _, _ ->
                val newValue = etValue.text.toString().trim()

                if (newValue.isEmpty()) {
                    Toast.makeText(
                        this,
                        getString(R.string.lab_val_empty_value),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (newValue.length > ConstDbLaboratory.MAX_VALUE_LENGTH) {
                    Toast.makeText(
                        this,
                        getString(R.string.lab_val_max_length_value),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                viewModel.updateLaboratoryResult(resultId, newValue)
            }
            .setNegativeButton(getString(R.string.lab_btn_cancel), null)
            .show()
    }

    private fun showInactivateConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.lab_btn_inactivate))
            .setMessage(getString(R.string.lab_msg_confirm_inactivate))
            .setPositiveButton(getString(R.string.lab_btn_confirm)) { _, _ ->
                viewModel.inactivateLaboratoryResult(resultId)
            }
            .setNegativeButton(getString(R.string.lab_btn_cancel), null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
