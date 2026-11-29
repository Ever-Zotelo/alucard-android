package com.alucard.game.auth.reset

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import com.alucard.game.R
import com.alucard.game.auth.toMessage
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.databinding.FragmentPasswordResetBinding

/** Recuperar contraseña con el código que se mostró al crear la cuenta. */
class PasswordResetFragment :
    BindingFragment<FragmentPasswordResetBinding>(FragmentPasswordResetBinding::inflate) {

    private val viewModel: PasswordResetViewModel by viewModels { PasswordResetViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.resetContent.applySafeAreaPadding()

        with(binding) {
            emailInput.doAfterTextChanged { viewModel.onEmailChanged(it?.toString().orEmpty()) }
            codeInput.doAfterTextChanged { viewModel.onCodeChanged(it?.toString().orEmpty()) }
            passwordInput.doAfterTextChanged { viewModel.onPasswordChanged(it?.toString().orEmpty()) }
            confirmInput.doAfterTextChanged { viewModel.onConfirmationChanged(it?.toString().orEmpty()) }
            confirmInput.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    viewModel.onSubmitClicked()
                    true
                } else {
                    false
                }
            }
            submitButton.setOnGameClickListener(confirm = true) { viewModel.onSubmitClicked() }
            backToLoginButton.setOnGameClickListener { viewModel.onBackClicked() }
            doneBackButton.setOnGameClickListener { viewModel.onBackClicked() }
        }

        collectWhileStarted(viewModel.uiState, ::render)
        collectWhileStarted(viewModel.events) { event ->
            when (event) {
                PasswordResetEvent.NavigateBack -> navigateBackFrom(R.id.passwordResetFragment)
            }
        }
    }

    private fun render(state: PasswordResetUiState) {
        val context = requireContext()
        with(binding) {
            formGroup.isVisible = !state.isDone
            doneGroup.isVisible = state.isDone

            emailLayout.error = state.emailError?.toMessage(context)
            codeLayout.error = state.codeError?.toMessage(context)
            passwordLayout.error = state.passwordError?.toMessage(context)
            confirmLayout.error = state.confirmationError?.toMessage(context)
            formErrorText.text = state.formError?.toMessage(context)
            formErrorText.isVisible = state.formError != null

            submitProgress.isVisible = state.isLoading
            submitButton.isEnabled = !state.isLoading
            submitButton.setText(if (state.isLoading) R.string.reset_submitting else R.string.reset_submit)
            emailLayout.isEnabled = !state.isLoading
            codeLayout.isEnabled = !state.isLoading
            passwordLayout.isEnabled = !state.isLoading
            confirmLayout.isEnabled = !state.isLoading
            backToLoginButton.isEnabled = !state.isLoading
        }
    }
}
