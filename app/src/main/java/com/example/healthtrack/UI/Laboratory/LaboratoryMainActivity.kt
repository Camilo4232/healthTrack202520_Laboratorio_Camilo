package com.example.healthtrack.UI.Laboratory

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.ViewModel.Laboratory.LaboratoryViewModel

/**
 * Activity principal del módulo de Laboratorio
 * Muestra el historial completo de resultados de laboratorio
 */
class LaboratoryMainActivity : AppCompatActivity() {

    private lateinit var viewModel: LaboratoryViewModel
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnAddResult: Button
    private lateinit var adapter: LaboratoryResultAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laboratory_main)

        // Configurar ActionBar
        supportActionBar?.title = getString(R.string.laboratory_module_title)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Inicializar ViewModel
        viewModel = ViewModelProvider(this)[LaboratoryViewModel::class.java]

        // Inicializar vistas
        initViews()

        // Configurar RecyclerView
        setupRecyclerView()

        // Observar cambios
        observeViewModel()

        // Cargar datos
        loadData()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerViewResults)
        progressBar = findViewById(R.id.progressBar)
        btnAddResult = findViewById(R.id.btnAddResult)

        // Botón para agregar nuevo resultado
        btnAddResult.setOnClickListener {
            val intent = Intent(this, LaboratoryRegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = LaboratoryResultAdapter(
            emptyList(),
            onItemClick = { result ->
                // Abrir detalle del resultado
                val intent = Intent(this, LaboratoryDetailActivity::class.java)
                intent.putExtra("RESULT_ID", result.id)
                startActivity(intent)
            }
        )
        recyclerView.adapter = adapter
    }

    private fun observeViewModel() {
        // Observar resultados de laboratorio
        viewModel.laboratoryResults.observe(this) { results ->
            adapter.updateData(results)
        }

        // Observar estado de carga
        viewModel.loading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
        }

        // Observar resultados de operaciones
        viewModel.operationResult.observe(this) { result ->
            result?.let {
                it.onSuccess { message ->
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
                it.onFailure { error ->
                    Toast.makeText(this, error.message ?: getString(R.string.lab_msg_error_generic), Toast.LENGTH_SHORT).show()
                }
                viewModel.clearOperationResult()
            }
        }
    }

    private fun loadData() {
        viewModel.loadLaboratoryHistory()
    }

    override fun onResume() {
        super.onResume()
        // Recargar datos al volver a la actividad
        loadData()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
