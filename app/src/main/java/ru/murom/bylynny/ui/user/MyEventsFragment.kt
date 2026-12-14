package ru.murom.bylynny.ui.user

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.databinding.FragmentUserEventsListBinding
import ru.murom.bylynny.ui.detail.EventDetailFragment
import ru.murom.bylynny.ui.home.EventAdapter

/**
 * Вкладка «Мои мероприятия»: отображает события, на которые зарегистрирован пользователь.
 */
class MyEventsFragment : Fragment() {

    private var _binding: FragmentUserEventsListBinding? = null
    private val binding get() = _binding!!

    private var adapter: EventAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserEventsListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvUserEvents.layoutManager = LinearLayoutManager(requireContext())
        renderRegisteredEvents()
    }

    private fun renderRegisteredEvents() {
        val mainActivity = requireActivity() as MainActivity
        val currentUser = mainActivity.sessionManager.getCurrentUser()

        if (currentUser == null) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = "Войдите в аккаунт, чтобы увидеть свои регистрации на мероприятия."
            binding.rvUserEvents.visibility = View.GONE
            return
        }

        val registeredEvents = mainActivity.repository.getUserRegisteredEvents(currentUser.id)
        val favoriteIds = mainActivity.repository.getFavoriteEvents(currentUser.id).map { it.id }.toSet()

        if (registeredEvents.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = "Вы ещё не зарегистрированы ни на одно мероприятие."
            binding.rvUserEvents.visibility = View.GONE
            return
        }

        binding.tvEmptyState.visibility = View.GONE
        binding.rvUserEvents.visibility = View.VISIBLE

        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = EventAdapter(
                items = registeredEvents,
                favoriteIds = favoriteIds,
                onEventClick = { event ->
                    mainActivity.openFragment(
                        EventDetailFragment.newInstance(event.id),
                        addToBackStack = true
                    )
                },
                onFavoriteClick = { event ->
                    mainActivity.repository.toggleFavorite(currentUser.id, event.id)
                    renderRegisteredEvents()
                }
            ).also { binding.rvUserEvents.adapter = it }
        } else {
            currentAdapter.updateData(registeredEvents, favoriteIds)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        adapter = null
        _binding = null
    }
}