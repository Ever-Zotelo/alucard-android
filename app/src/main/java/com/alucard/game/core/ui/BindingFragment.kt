package com.alucard.game.core.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewbinding.ViewBinding

/**
 * Fragment base que gestiona el ViewBinding y lo libera al destruir la vista,
 * para no retener vistas en memoria mientras el fragment está en la pila.
 *
 * Uso: class LoginFragment : BindingFragment<FragmentLoginBinding>(FragmentLoginBinding::inflate)
 */
abstract class BindingFragment<VB : ViewBinding>(
    private val inflateBinding: (LayoutInflater, ViewGroup?, Boolean) -> VB,
) : Fragment() {

    private var _binding: VB? = null

    protected val binding: VB
        get() = checkNotNull(_binding) { "El binding solo existe entre onCreateView y onDestroyView" }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val newBinding = inflateBinding(inflater, container, false)
        _binding = newBinding
        return newBinding.root
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
