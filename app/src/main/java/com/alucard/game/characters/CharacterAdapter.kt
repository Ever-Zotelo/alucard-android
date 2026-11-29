package com.alucard.game.characters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.databinding.ItemCharacterBinding

/** Tarjetas del catálogo de personajes. */
class CharacterAdapter(
    private val onClick: (CharacterCard) -> Unit,
) : ListAdapter<CharacterCard, CharacterAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemCharacterBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemCharacterBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(card: CharacterCard) = with(binding) {
            val visuals = CharacterResources.of(card.character)
            val context = root.context
            portraitImage.setImageResource(visuals.portrait)
            nameText.setText(visuals.name)
            descriptionText.setText(visuals.description)
            typeText.setText(CharacterResources.typeLabel(card.character.type))

            root.isSelected = card.isSelected
            selectedBadge.isVisible = card.isSelected
            lockedBadge.isVisible = !card.isUnlocked
            root.isEnabled = card.isUnlocked
            root.alpha = if (card.isUnlocked) 1f else LOCKED_ALPHA

            val stateText = when {
                card.isSelected -> context.getString(R.string.characters_state_selected)
                !card.isUnlocked -> context.getString(R.string.characters_state_locked)
                else -> context.getString(R.string.characters_state_available)
            }
            root.contentDescription = context.getString(
                R.string.cd_character_card,
                context.getString(visuals.name),
                context.getString(CharacterResources.typeLabel(card.character.type)),
                stateText,
            )
            root.setOnGameClickListener { onClick(card) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CharacterCard>() {
        override fun areItemsTheSame(oldItem: CharacterCard, newItem: CharacterCard) =
            oldItem.character.id == newItem.character.id

        override fun areContentsTheSame(oldItem: CharacterCard, newItem: CharacterCard) = oldItem == newItem
    }

    private companion object {
        const val LOCKED_ALPHA = 0.45f
    }
}
