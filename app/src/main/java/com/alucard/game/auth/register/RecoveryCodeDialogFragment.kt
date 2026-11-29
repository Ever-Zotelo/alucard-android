package com.alucard.game.auth.register

import android.app.Dialog
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.widget.Toast
import androidx.core.content.getSystemService
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.databinding.DialogRecoveryCodeBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Muestra una sola vez el código de recuperación de la cuenta recién creada.
 * Sin servidor no hay correo de recuperación: este código es la única forma
 * de cambiar la contraseña si se olvida.
 */
class RecoveryCodeDialogFragment : DialogFragment() {

    private val code: String get() = requireArguments().getString(ARG_CODE).orEmpty()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val binding = DialogRecoveryCodeBinding.inflate(layoutInflater)
        binding.recoveryCodeText.text = code

        binding.copyButton.setOnGameClickListener { copyToClipboard() }
        binding.savedCheckbox.setOnCheckedChangeListener { _, checked -> binding.continueButton.isEnabled = checked }
        binding.continueButton.isEnabled = binding.savedCheckbox.isChecked
        binding.continueButton.setOnGameClickListener(confirm = true) {
            setFragmentResult(REQUEST_KEY, Bundle.EMPTY)
            dismiss()
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .create()
    }

    private fun copyToClipboard() {
        val clipboard = requireContext().getSystemService<ClipboardManager>() ?: return
        val clip = ClipData.newPlainText(getString(R.string.recovery_clip_label), code)
        // Android 13+: marca el contenido como sensible para que no se muestre en la vista previa.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
        // Android 13+ ya muestra su propio aviso al copiar.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), R.string.recovery_copied, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val TAG = "recovery_code_dialog"
        const val REQUEST_KEY = "recovery_code_request"
        private const val ARG_CODE = "code"

        fun newInstance(code: String) = RecoveryCodeDialogFragment().apply {
            arguments = bundleOf(ARG_CODE to code)
        }
    }
}
