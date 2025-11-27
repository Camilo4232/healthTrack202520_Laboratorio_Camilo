package com.example.healthtrack.UI.Laboratory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.healthtrack.R
import com.example.healthtrack.Model.Laboratory.AttentionDTO
import com.google.android.material.chip.Chip
import android.widget.TextView

/**
 * Adapter para mostrar la lista de atenciones (citas/emergencias) del paciente
 */
class AttentionAdapter(
    private var attentions: List<AttentionDTO>,
    private val onItemClick: (AttentionDTO) -> Unit
) : RecyclerView.Adapter<AttentionAdapter.AttentionViewHolder>() {

    inner class AttentionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvType: TextView = itemView.findViewById(R.id.tvType)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val chipStatus: Chip = itemView.findViewById(R.id.chipStatus)

        fun bind(attention: AttentionDTO) {
            // Tipo de atención
            tvType.text = when (attention.type) {
                "APPOINTMENT" -> "CITA"
                "EMERGENCY" -> "EMERGENCIA"
                else -> attention.type
            }

            // Fecha
            tvDate.text = attention.date

            // Estado
            chipStatus.text = when (attention.status) {
                "PENDING" -> "PENDIENTE"
                "IN_PROGRESS" -> "EN PROGRESO"
                "COMPLETED" -> "FINALIZADA"
                else -> attention.status
            }

            // Color del chip según estado
            chipStatus.setChipBackgroundColorResource(
                when (attention.status) {
                    "IN_PROGRESS" -> R.color.colorAccent
                    "COMPLETED" -> R.color.colorTextPrimary
                    "PENDING" -> R.color.colorPrimary
                    else -> R.color.colorTextSecondary
                }
            )

            itemView.setOnClickListener {
                onItemClick(attention)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttentionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_appointment, parent, false)
        return AttentionViewHolder(view)
    }

    override fun onBindViewHolder(holder: AttentionViewHolder, position: Int) {
        holder.bind(attentions[position])
    }

    override fun getItemCount(): Int = attentions.size

    fun updateData(newAttentions: List<AttentionDTO>) {
        attentions = newAttentions
        notifyDataSetChanged()
    }
}
