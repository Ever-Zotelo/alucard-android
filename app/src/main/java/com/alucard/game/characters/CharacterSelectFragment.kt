package com.alucard.game.characters

import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.databinding.FragmentCharactersBinding
import com.google.android.material.snackbar.Snackbar

/** Catálogo de personajes en un RecyclerView en cuadrícula. */
class CharacterSelectFragment :
    BindingFragment<FragmentCharactersBinding>(FragmentCharactersBinding::inflate) {

    private val viewModel: CharacterSelectViewModel by viewModels { CharacterSelectViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.charactersContent.applySafeAreaPadding()

        val adapter = CharacterAdapter(viewModel::onCharacterClicked)
        binding.charactersList.layoutManager =
            GridLayoutManager(requireContext(), resources.getInteger(R.integer.character_grid_columns))
        binding.charactersList.adapter = adapter
        binding.charactersList.setHasFixedSize(true)

        binding.backButton.setOnGameClickListener { navigateBackFrom(R.id.characterSelectFragment) }

        collectWhileStarted(viewModel.cards, adapter::submitList)
        collectWhileStarted(viewModel.events) { event ->
            val message = when (event) {
                is CharacterSelectEvent.Selected -> getString(
                    R.string.characters_selected_message,
                    getString(CharacterResources.of(event.character).name),
                )
                CharacterSelectEvent.Failed -> getString(R.string.error_unknown)
            }
            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        }
    }
}
