package com.alucard.game.auth.splash

import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import com.alucard.game.R
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentSplashBinding

/** Pantalla de carga: título, brasas y comprobación de sesión. */
class SplashFragment : BindingFragment<FragmentSplashBinding>(FragmentSplashBinding::inflate) {

    private val viewModel: SplashViewModel by viewModels { SplashViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.splashContent.applySafeAreaPadding()

        if (savedInstanceState == null) {
            binding.splashContent.alpha = 0f
            binding.splashContent.animate()
                .alpha(1f)
                .setDuration(TITLE_FADE_MS)
                .start()
        }

        collectWhileStarted(viewModel.destination) { destination ->
            when (destination) {
                SplashDestination.LOGIN -> navigateFrom(R.id.splashFragment, R.id.action_splash_to_login)
                SplashDestination.HOME -> navigateFrom(R.id.splashFragment, R.id.action_splash_to_home)
                null -> Unit
            }
        }
    }

    override fun onDestroyView() {
        binding.splashContent.animate().cancel()
        super.onDestroyView()
    }

    private companion object {
        const val TITLE_FADE_MS = 700L
    }
}
