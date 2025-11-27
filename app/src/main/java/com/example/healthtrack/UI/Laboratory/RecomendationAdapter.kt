package com.example.healthtrack.UI.Laboratory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.Model.Laboratory.LaboratoryRecomendation
import com.google.android.material.textview.MaterialTextView

/**
 * Adapter para mostrar la lista de recomendaciones clínicas
 */
class RecomendationAdapter(
    private var recomendations: List<LaboratoryRecomendation>
) : RecyclerView.Adapter<RecomendationAdapter.RecomendationViewHolder>() {

    inner class RecomendationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvRecomendation: MaterialTextView = itemView.findViewById(R.id.tvRecomendation)
        val tvNumber: MaterialTextView = itemView.findViewById(R.id.tvNumber)

        fun bind(recomendation: LaboratoryRecomendation, position: Int) {
            tvNumber.text = "${position + 1}."
            tvRecomendation.text = recomendation.recomendation
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecomendationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recomendation, parent, false)
        return RecomendationViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecomendationViewHolder, position: Int) {
        holder.bind(recomendations[position], position)
    }

    override fun getItemCount(): Int = recomendations.size

    fun updateData(newRecomendations: List<LaboratoryRecomendation>) {
        recomendations = newRecomendations
        notifyDataSetChanged()
    }
}
