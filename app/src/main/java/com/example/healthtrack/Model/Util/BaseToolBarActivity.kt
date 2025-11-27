package com.example.healthtrack.Model.Util

import android.app.Activity
import android.content.Intent
import com.example.healthtrack.UI.Util.MainActivity
import com.example.healthtrack.UI.Laboratory.LaboratoryMainActivity
import com.example.healthtrack.UI.Laboratory.LaboratoryRegisterActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.snackbar.Snackbar
import com.example.healthtrack.R

/**
 * Auxiliary class that allows configuring a MaterialToolbar in any Activity without the need to inherit from a base class.
 */
object ToolbarManager {

    /**
     * Configures the toolbar and associates menu actions.
     *
     * @param activity The Activity where the toolbar is located.
     * @param toolbarId The ID of the MaterialToolbar defined in the layout.
     * @param title The title to be displayed on the toolbar.
     * @param role The name of the role of the logged-in user.
     * @param idPatient The identifier of the logged-in patient.
     * @param idDoctor The identifier of the logged-in doctor.
     */
    fun setup(activity: Activity,
              toolbarId: Int,
              title: String,
              role: String?,
              idPatient: Int?,
              idDoctor: Int?) {
        val toolbar = activity.findViewById<MaterialToolbar>(toolbarId)
        toolbar.title = title

        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {

                // MANAGEMENT MENU
                R.id.menu_patients -> {showSnack(activity, "Patient Management selected")
                    //NOTE: Replace with the corresponding activity.
                    //Todo
                    openActivity(activity, MainActivity::class.java, role, idPatient, idDoctor)
                }

                R.id.menu_users_type -> showSnack(activity, "User Type Management selected")
                R.id.menu_users -> showSnack(activity, "User Management selected")
                R.id.menu_doctors -> showSnack(activity, "Doctor Management selected")
                R.id.menu_specialists -> showSnack(activity, "Specialist Management selected")
                R.id.menu_doctor_specialists -> showSnack(activity, "Doctor–Specialist relation selected")
                R.id.menu_services_type -> showSnack(activity, "Service Type Management selected")
                R.id.menu_treatment_component -> showSnack(activity, "Treatment Component selected")
                R.id.menu_medication -> showSnack(activity, "Medication Management selected")
                R.id.menu_type_feedback -> showSnack(activity, "Feedback Type Management selected")
                R.id.menu_feedback -> showSnack(activity, "Feedback Management selected")
                R.id.menu_clients -> showSnack(activity, "Client Management selected")
                R.id.menu_plans -> showSnack(activity, "Plans Management selected")
                R.id.menu_agent -> showSnack(activity, "Agent Management selected")
                R.id.menu_affiliations -> showSnack(activity, "Affiliation Management selected")

                // MEDICAL PROCESSES MENU
                R.id.menu_emergencies -> showSnack(activity, "Emergency Management selected")
                R.id.menu_emergencies_process -> showSnack(activity, "Emergency Process selected")
                R.id.menu_appointments -> showSnack(activity, "Appointment Management selected")
                R.id.menu_treatments -> showSnack(activity, "Treatment Management selected")
                R.id.menu_invoice -> showSnack(activity, "Invoice Management selected")
                R.id.menu_laboratory -> {
                    showSnack(activity, "Laboratory Management selected")
                    openActivity(activity, LaboratoryRegisterActivity::class.java, role, idPatient, idDoctor)
                }
                R.id.menu_prescription -> showSnack(activity, "Prescription Management selected")

                else -> false
            }
        }
    }

    // Displays a visual feedback message on the screen
    private fun showSnack(activity: Activity, message: String): Boolean {
        Snackbar.make(activity.findViewById(android.R.id.content), message, Snackbar.LENGTH_SHORT)
            .setBackgroundTint(activity.getColor(R.color.colorPrimary))
            .setTextColor(activity.getColor(R.color.colorButtonText))
            .show()
        return true
    }

    //Invokes the execution of a new activity, passing the reference values as parameters.
    private fun openActivity(
        activity: Activity,
        target: Class<*>,
        role: String?,
        idPatient: Int?,
        idDoctor: Int?
    ): Boolean {
        val intent = Intent(activity, target).apply {
            putExtra("ROLE", role)
            putExtra("ID_PATIENT", idPatient)
            putExtra("ID_DOCTOR", idDoctor)
        }
        activity.startActivity(intent)
        return true
    }
}