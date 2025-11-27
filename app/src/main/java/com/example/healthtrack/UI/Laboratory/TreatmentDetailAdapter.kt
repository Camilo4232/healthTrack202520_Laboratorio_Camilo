package com.example.healthtrack.UI.Laboratory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.Model.Laboratory.TreatmentWithResultsDTO
import android.widget.TextView

/**
 * Adapter para mostrar tratamientos de laboratorio con sus resultados (expandible)
 */
class TreatmentDetailAdapter(
    private var treatments: List<TreatmentWithResultsDTO>
) : RecyclerView.Adapter<TreatmentDetailAdapter.TreatmentViewHolder>() {

    private val expandedPositions = mutableSetOf<Int>()

    inner class TreatmentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTreatmentName: TextView = itemView.findViewById(R.id.tvTreatmentName)
        val tvResultCount: TextView = itemView.findViewById(R.id.tvResultCount)
        val recyclerResults: RecyclerView = itemView.findViewById(R.id.recyclerResults)
        val expandIcon: TextView = itemView.findViewById(R.id.expandIcon)

        fun bind(treatmentWithResults: TreatmentWithResultsDTO, position: Int) {
            val treatment = treatmentWithResults.treatment
            val results = treatmentWithResults.results

            tvTreatmentName.text = treatment.description
            tvResultCount.text = "${results.size} resultado(s)"

            val isExpanded = expandedPositions.contains(position)
            recyclerResults.visibility = if (isExpanded) View.VISIBLE else View.GONE
            expandIcon.text = if (isExpanded) "▼" else "►"

            if (isExpanded) {
                recyclerResults.layoutManager = LinearLayoutManager(itemView.context)
                recyclerResults.adapter = LaboratoryResultAdapter(results) { result ->
                    // Click en resultado individual - abrir detalle con CRUD
                    val intent = android.content.Intent(itemView.context, LaboratoryDetailActivity::class.java)
                    intent.putExtra("RESULT_ID", result.id)
                    itemView.context.startActivity(intent)
                }
            }

            itemView.setOnClickListener {
                if (expandedPositions.contains(position)) {
                    expandedPositions.remove(position)
                } else {
                    expandedPositions.add(position)
                }
                notifyItemChanged(position)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TreatmentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_treatment_detail, parent, false)
        return TreatmentViewHolder(view)
    }

    override fun onBindViewHolder(holder: TreatmentViewHolder, position: Int) {
        holder.bind(treatments[position], position)
    }

    override fun getItemCount(): Int = treatments.size

    fun updateData(newTreatments: List<TreatmentWithResultsDTO>) {
        treatments = newTreatments
        expandedPositions.clear()
        notifyDataSetChanged()
    }
}
