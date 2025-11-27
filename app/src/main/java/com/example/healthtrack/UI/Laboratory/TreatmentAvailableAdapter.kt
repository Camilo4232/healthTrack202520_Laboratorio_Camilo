package com.example.healthtrack.UI.Laboratory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.Model.Laboratory.TreatmentDetailDTO
import com.google.android.material.textview.MaterialTextView

/**
 * Adapter para mostrar tratamientos de laboratorio disponibles (sin resultado)
 */
class TreatmentAvailableAdapter(
    private var treatments: List<TreatmentDetailDTO>,
    private val onItemClick: (TreatmentDetailDTO) -> Unit
) : RecyclerView.Adapter<TreatmentAvailableAdapter.TreatmentViewHolder>() {

    inner class TreatmentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTreatmentName: MaterialTextView = itemView.findViewById(R.id.tvTreatmentName)
        val tvTreatmentId: MaterialTextView = itemView.findViewById(R.id.tvTreatmentId)

        fun bind(treatment: TreatmentDetailDTO) {
            tvTreatmentName.text = treatment.description
            tvTreatmentId.text = "ID: ${treatment.id}"

            itemView.setOnClickListener {
                onItemClick(treatment)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TreatmentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_treatment_available, parent, false)
        return TreatmentViewHolder(view)
    }

    override fun onBindViewHolder(holder: TreatmentViewHolder, position: Int) {
        holder.bind(treatments[position])
    }

    override fun getItemCount(): Int = treatments.size

    fun updateData(newTreatments: List<TreatmentDetailDTO>) {
        treatments = newTreatments
        notifyDataSetChanged()
    }
}
