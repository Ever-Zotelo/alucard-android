package com.alucard.game.auth.register

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.alucard.game.R
import com.alucard.game.auth.login.LoginFragment
import com.alucard.game.auth.terms.TermsDialogFragment
import com.alucard.game.auth.toMessage
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentRegisterBinding

/** Registro: nombre de jugador, correo y contraseña repetida. */
class RegisterFragment : BindingFragment<FragmentRegisterBinding>(FragmentRegisterBinding::inflate) {

    private val viewModel: RegisterViewModel by viewModels { RegisterViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.registerContent.applySafeAreaPadding()

        with(binding) {
            playerNameInput.doAfterTextChanged { viewModel.onPlayerNameChanged(it?.toString().orEmpty()) }
            emailInput.doAfterTextChanged { viewModel.onEmailChanged(it?.toString().orEmpty()) }
            passwordInput.doAfterTextChanged { viewModel.onPasswordChanged(it?.toString().orEmpty()) }
            confirmInput.doAfterTextChanged { viewModel.onConfirmationChanged(it?.toString().orEmpty()) }
            confirmInput.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    viewModel.onCreateAccountClicked()
                    true
                } else {
                    false
                }
            }
            createAccountButton.setOnGameClickListener(confirm = true) { viewModel.onCreateAccountClicked() }
            backToLoginButton.setOnGameClickListener { viewModel.onBackToLoginClicked() }
        }

        childFragmentManager.setFragmentResultListener(RecoveryCodeDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, _ ->
            viewModel.onRecoveryCodeSaved()
        }
        childFragmentManager.setFragmentResultListener(TermsDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, result ->
            viewModel.onTermsAnswered(result.getBoolean(TermsDialogFragment.RESULT_ACCEPTED))
        }

        collectWhileStarted(viewModel.uiState, ::render)
        collectWhileStarted(viewModel.events, ::handleEvent)
    }

    private fun render(state: RegisterUiState) {
        val context = requireContext()
        with(binding) {
            playerNameLayout.error = state.playerNameError?.toMessage(context)
            emailLayout.error = state.emailError?.toMessage(context)
            passwordLayout.error = state.passwordError?.toMessage(context)
            confirmLayout.error = state.confirmationError?.toMessage(context)

            formErrorText.text = state.formError?.toMessage(context)
            formErrorText.isVisible = state.formError != null

            createAccountProgress.isVisible = state.isLoading
            createAccountButton.isEnabled = !state.isLoading
            createAccountButton.setText(
                if (state.isLoading) R.string.register_submitting else R.string.register_submit,
            )
            playerNameLayout.isEnabled = !state.isLoading
            emailLayout.isEnabled = !state.isLoading
            passwordLayout.isEnabled = !state.isLoading
            confirmLayout.isEnabled = !state.isLoading
            backToLoginButton.isEnabled = !state.isLoading
        }
    }

    private fun handleEvent(event: RegisterEvent) {
        when (event) {
            is RegisterEvent.ShowRecoveryCode -> {
                if (childFragmentManager.findFragmentByTag(RecoveryCodeDialogFragment.TAG) == null) {
                    RecoveryCodeDialogFragment.newInstance(event.code)
                        .show(childFragmentManager, RecoveryCodeDialogFragment.TAG)
                }
            }
            RegisterEvent.ShowTerms -> {
                if (childFragmentManager.findFragmentByTag(TermsDialogFragment.TAG) == null) {
                    TermsDialogFragment().show(childFragmentManager, TermsDialogFragment.TAG)
                }
            }
            RegisterEvent.NavigateToHome -> navigateFrom(R.id.registerFragment, R.id.action_register_to_home)
            RegisterEvent.NavigateBack -> navigateBackFrom(R.id.registerFragment)
            is RegisterEvent.NavigateBackWithNotice -> {
                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                    LoginFragment.NOTICE_KEY,
                    event.notice.name,
                )
                navigateBackFrom(R.id.registerFragment)
            }
        }
    }
}
