package ru.murom.bylynny

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

/**
 * Временный экран-заглушка для проверки навигации по вкладкам.
 */
class PlaceholderTabFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val label = arguments?.getString(ARG_TEXT).orEmpty()
        return FrameLayout(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addView(
                TextView(requireContext()).apply {
                    text = label
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setPadding(24, 24, 24, 24)
                }
            )
        }
    }

    companion object {
        private const val ARG_TEXT = "arg_text"

        fun newInstance(text: String): PlaceholderTabFragment {
            return PlaceholderTabFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TEXT, text)
                }
            }
        }
    }
}