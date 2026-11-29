package com.alucard.game.auth.login

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.alucard.game.R
import com.alucard.game.auth.terms.TermsDialogFragment
import com.alucard.game.auth.toMessage
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentLoginBinding
import com.alucard.game.domain.auth.AuthError

/** Pantalla de inicio de sesión sobre la ilustración del castillo. */
class LoginFragment : BindingFragment<FragmentLoginBinding>(FragmentLoginBinding::inflate) {

    private val viewModel: LoginViewModel by viewModels { LoginViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.loginContent.applySafeAreaPadding()

        binding.emailInput.doAfterTextChanged { viewModel.onEmailChanged(it?.toString().orEmpty()) }
        binding.passwordInput.doAfterTextChanged { viewModel.onPasswordChanged(it?.toString().orEmpty()) }
        binding.passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                viewModel.onSignInClicked()
                true
            } else {
                false
            }
        }

        binding.signInButton.setOnGameClickListener(confirm = true) { viewModel.onSignInClicked() }
        binding.createAccountButton.setOnGameClickListener { viewModel.onCreateAccountClicked() }
        binding.forgotPasswordButton.setOnGameClickListener { viewModel.onForgotPasswordClicked() }

        // Respuesta del pop-up de condiciones (sobrevive a la recreación de la pantalla).
        childFragmentManager.setFragmentResultListener(TermsDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, result ->
            viewModel.onTermsAnswered(result.getBoolean(TermsDialogFragment.RESULT_ACCEPTED))
        }

        consumeNoticeFromOtherScreens()
        collectWhileStarted(viewModel.uiState, ::render)
        collectWhileStarted(viewModel.events, ::handleEvent)
    }

    private fun render(state: LoginUiState) {
        val context = requireContext()
        with(binding) {
            emailLayout.error = state.emailError?.toMessage(context)
            passwordLayout.error = state.passwordError?.toMessage(context)

            formErrorText.text = state.formError?.toMessage(context)
            formErrorText.isVisible = state.formError != null

            signInProgress.isVisible = state.isLoading
            signInButton.isEnabled = !state.isLoading
            signInButton.setText(if (state.isLoading) R.string.login_signing_in else R.string.login_sign_in)
            emailLayout.isEnabled = !state.isLoading
            passwordLayout.isEnabled = !state.isLoading
            createAccountButton.isEnabled = !state.isLoading
            forgotPasswordButton.isEnabled = !state.isLoading
        }
    }

    private fun handleEvent(event: LoginEvent) {
        when (event) {
            LoginEvent.NavigateToRegister ->
                navigateFrom(R.id.loginFragment, R.id.action_login_to_register)
            LoginEvent.NavigateToPasswordReset ->
                navigateFrom(R.id.loginFragment, R.id.action_login_to_password_reset)
            LoginEvent.ShowTerms -> showTerms()
            LoginEvent.NavigateToHome -> navigateFrom(R.id.loginFragment, R.id.action_login_to_home)
        }
    }

    private fun showTerms() {
        if (childFragmentManager.findFragmentByTag(TermsDialogFragment.TAG) == null) {
            TermsDialogFragment().show(childFragmentManager, TermsDialogFragment.TAG)
        }
    }

    /** El registro deja aquí un aviso si el jugador rechaza las condiciones. */
    private fun consumeNoticeFromOtherScreens() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        handle.get<String>(NOTICE_KEY)?.let { name ->
            AuthError.entries.firstOrNull { it.name == name }?.let(viewModel::showNotice)
            handle.remove<String>(NOTICE_KEY)
        }
    }

    companion object {
        const val NOTICE_KEY = "login_notice"
    }
}
