package com.alucard.game.settings

import android.os.Bundle
import android.view.View
import androidx.annotation.IdRes
import androidx.fragment.app.viewModels
import com.alucard.game.AlucardApp
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.locale.AppLanguage
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.databinding.FragmentSettingsBinding
import com.alucard.game.domain.settings.GameSettings
import com.alucard.game.domain.settings.Handedness
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar

/**
 * Opciones: sonido, vibración, idioma y controles.
 * Se abre desde el menú principal (y más adelante desde el menú de juego y la pausa);
 * «Volver» regresa siempre a la pantalla de origen.
 */
class SettingsFragment : BindingFragment<FragmentSettingsBinding>(FragmentSettingsBinding::inflate) {

    private val viewModel: SettingsViewModel by viewModels { SettingsViewModel.Factory }
    private val container get() = (requireActivity().application as AlucardApp).container

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.settingsContent.applySafeAreaPadding()

        setUpSound()
        setUpVibration()
        setUpLanguage()
        setUpControls()

        binding.restoreButton.setOnGameClickListener { confirmRestore() }
        binding.backButton.setOnGameClickListener { navigateBackFrom(R.id.settingsFragment) }

        collectWhileStarted(viewModel.settings, ::render)
    }

    private fun setUpSound() = with(binding) {
        masterVolumeSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) viewModel.onMasterVolumeChanged(value.toInt())
        }
        effectsVolumeSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) viewModel.onEffectsVolumeChanged(value.toInt())
        }
        // Al soltar el control de efectos suena un clic de prueba con el volumen nuevo.
        effectsVolumeSlider.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) = Unit
            override fun onStopTrackingTouch(slider: Slider) = container.audio.playClick()
        })
        // Solo se guarda si el cambio viene del jugador (render deja el estado igual al guardado).
        musicSwitch.setOnCheckedChangeListener { _, checked ->
            if (checked != viewModel.settings.value.musicEnabled) viewModel.onMusicToggled(checked)
        }
    }

    private fun setUpVibration() {
        binding.vibrationSwitch.setOnCheckedChangeListener { _, checked ->
            if (checked == viewModel.settings.value.vibrationEnabled) return@setOnCheckedChangeListener
            viewModel.onVibrationToggled(checked)
            if (checked) container.haptics.preview()
        }
    }

    private fun setUpLanguage() {
        binding.languageGroup.check(languageButtonId(AppLanguage.current()))
        binding.languageGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val language = when (checkedId) {
                R.id.language_spanish -> AppLanguage.SPANISH
                R.id.language_english -> AppLanguage.ENGLISH
                else -> AppLanguage.SYSTEM
            }
            container.audio.playClick()
            // Android vuelve a crear la pantalla con los textos en el idioma nuevo.
            AppLanguage.apply(language)
        }
    }

    private fun setUpControls() {
        binding.handednessGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val handedness = if (checkedId == R.id.handedness_left) Handedness.LEFT else Handedness.RIGHT
            if (handedness != viewModel.settings.value.handedness) {
                container.audio.playClick()
                viewModel.onHandednessChanged(handedness)
            }
        }
    }

    private fun render(settings: GameSettings) = with(binding) {
        if (masterVolumeSlider.value.toInt() != settings.masterVolume) {
            masterVolumeSlider.value = settings.masterVolume.toFloat()
        }
        masterVolumeValue.text = getString(R.string.settings_percent, settings.masterVolume)

        if (effectsVolumeSlider.value.toInt() != settings.effectsVolume) {
            effectsVolumeSlider.value = settings.effectsVolume.toFloat()
        }
        effectsVolumeValue.text = getString(R.string.settings_percent, settings.effectsVolume)

        if (musicSwitch.isChecked != settings.musicEnabled) musicSwitch.isChecked = settings.musicEnabled
        if (vibrationSwitch.isChecked != settings.vibrationEnabled) {
            vibrationSwitch.isChecked = settings.vibrationEnabled
        }

        val handednessId = if (settings.handedness == Handedness.LEFT) R.id.handedness_left else R.id.handedness_right
        if (handednessGroup.checkedButtonId != handednessId) handednessGroup.check(handednessId)
        handednessPreview.setText(
            if (settings.handedness == Handedness.LEFT) {
                R.string.settings_controls_left_preview
            } else {
                R.string.settings_controls_right_preview
            },
        )
    }

    private fun confirmRestore() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_restore_title)
            .setMessage(R.string.settings_restore_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.settings_restore_confirm) { _, _ ->
                viewModel.onRestoreConfirmed()
                Snackbar.make(binding.root, R.string.settings_restored, Snackbar.LENGTH_SHORT).show()
                // Si el idioma no era el del sistema, la pantalla se vuelve a crear.
                AppLanguage.apply(AppLanguage.SYSTEM)
            }
            .show()
    }

    @IdRes
    private fun languageButtonId(language: AppLanguage): Int = when (language) {
        AppLanguage.SYSTEM -> R.id.language_system
        AppLanguage.SPANISH -> R.id.language_spanish
        AppLanguage.ENGLISH -> R.id.language_english
    }
}
