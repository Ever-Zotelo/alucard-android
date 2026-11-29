package com.alucard.game.auth.terms

import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.databinding.DialogTermsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Pop-up de Condiciones de servicio y de uso.
 *
 * No se puede cerrar tocando fuera ni con «Atrás»: hay que aceptar (con la casilla
 * marcada) o rechazar. La respuesta llega a la pantalla que lo abrió con
 * setFragmentResultListener(REQUEST_KEY).
 */
class TermsDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val binding = DialogTermsBinding.inflate(layoutInflater)

        binding.acceptButton.isEnabled = binding.termsCheckbox.isChecked
        binding.termsCheckbox.setOnCheckedChangeListener { _, checked ->
            binding.acceptButton.isEnabled = checked
        }
        binding.acceptButton.setOnGameClickListener(confirm = true) { answer(accepted = true) }
        binding.declineButton.setOnGameClickListener { answer(accepted = false) }

        return MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .create()
    }

    private fun answer(accepted: Boolean) {
        setFragmentResult(REQUEST_KEY, bundleOf(RESULT_ACCEPTED to accepted))
        dismiss()
    }

    companion object {
        const val TAG = "terms_dialog"
        const val REQUEST_KEY = "terms_request"
        const val RESULT_ACCEPTED = "accepted"
    }
}
