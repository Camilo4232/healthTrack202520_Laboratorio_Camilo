package com.example.healthtrack.UI.Laboratory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.DB.Laboratory.ConstDbLaboratory
import com.example.healthtrack.Model.Laboratory.LaboratoryResultDetail
import com.google.android.material.chip.Chip
import android.widget.TextView

/**
 * Adapter para mostrar la lista de resultados de laboratorio
 */
class LaboratoryResultAdapter(
    private var results: List<LaboratoryResultDetail>,
    private val onItemClick: (LaboratoryResultDetail) -> Unit
) : RecyclerView.Adapter<LaboratoryResultAdapter.LaboratoryResultViewHolder>() {

    inner class LaboratoryResultViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTreatment: TextView = itemView.findViewById(R.id.tvTreatment)
        val tvValue: TextView = itemView.findViewById(R.id.tvValue)
        val tvPatient: TextView = itemView.findViewById(R.id.tvPatient)
        val chipStatus: Chip = itemView.findViewById(R.id.chipStatus)

        fun bind(result: LaboratoryResultDetail) {
            tvTreatment.text = result.treatmentDescription
            tvValue.text = result.value
            tvPatient.text = result.patientName

            // Configurar chip de estado
            chipStatus.text = if (result.status == ConstDbLaboratory.STATUS_ACTIVE)
                itemView.context.getString(R.string.lab_status_active)
            else
                itemView.context.getString(R.string.lab_status_inactive)

            chipStatus.setChipBackgroundColorResource(
                if (result.status == ConstDbLaboratory.STATUS_ACTIVE) R.color.colorAccent else R.color.colorTextPrimary
            )

            // Configurar click
            itemView.setOnClickListener {
                onItemClick(result)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LaboratoryResultViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_laboratory_result, parent, false)
        return LaboratoryResultViewHolder(view)
    }

    override fun onBindViewHolder(holder: LaboratoryResultViewHolder, position: Int) {
        holder.bind(results[position])
    }

    override fun getItemCount(): Int = results.size

    fun updateData(newResults: List<LaboratoryResultDetail>) {
        results = newResults
        notifyDataSetChanged()
    }
}
