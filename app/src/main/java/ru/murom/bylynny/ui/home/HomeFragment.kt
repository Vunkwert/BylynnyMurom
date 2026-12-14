package ru.murom.bylynny.ui.home

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.data.repository.EventFilter
import ru.murom.bylynny.databinding.FragmentHomeBinding
import ru.murom.bylynny.model.Event
import ru.murom.bylynny.model.EventType
import ru.murom.bylynny.ui.detail.EventDetailFragment
import java.util.Calendar
import java.util.Locale

/**
 * Вкладка «Главное»: календарь, фильтрация по дате, времени, типу,
 * возрасту и месту проведения, а также карточки мероприятий Мурома.
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private var selectedDate: String? = null
    private var selectedTime: String? = null
    private var eventTypes: List<EventType> = emptyList()
    private lateinit var adapter: EventAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity

        setupSpinners(mainActivity)
        setupRecyclerView(mainActivity)
        setupCalendarAndFilterButtons(mainActivity)

        loadEvents(mainActivity)
    }

    private fun setupSpinners(mainActivity: MainActivity) {
        val allTypeOption = EventType(id = 0L, name = "Все типы")
        eventTypes = listOf(allTypeOption) + mainActivity.repository.getEventTypes()

        val typeAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            eventTypes.map { it.name }
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerEventType.adapter = typeAdapter

        val ageOptions = listOf("Все", "0+", "6+", "12+", "16+", "18+")
        val ageAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            ageOptions
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerAgeRating.adapter = ageAdapter
    }

    private fun setupRecyclerView(mainActivity: MainActivity) {
        adapter = EventAdapter(
            items = emptyList(),
            favoriteIds = emptySet(),
            onEventClick = { event ->
                mainActivity.openFragment(
                    EventDetailFragment.newInstance(event.id),
                    addToBackStack = true
                )
            },
            onFavoriteClick = { event ->
                val user = mainActivity.sessionManager.getCurrentUser()
                if (user == null) {
                    Toast.makeText(
                        requireContext(),
                        "Войдите или зарегистрируйтесь, чтобы добавлять в Избранное",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val added = mainActivity.repository.toggleFavorite(user.id, event.id)
                    val msg = if (added) "Добавлено в Избранное" else "Удалено из Избранного"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    loadEvents(mainActivity)
                }
            }
        )

        binding.rvEvents.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEvents.adapter = adapter
    }

    private fun setupCalendarAndFilterButtons(mainActivity: MainActivity) {
        binding.btnPickDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val formatted = String.format(
                        Locale.US,
                        "%04d-%02d-%02d",
                        year,
                        month + 1,
                        dayOfMonth
                    )
                    selectedDate = formatted
                    binding.btnPickDate.text = "Дата: $formatted"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.btnPickTime.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minute ->
                    val formatted = String.format(
                        Locale.US,
                        "%02d:%02d",
                        hourOfDay,
                        minute
                    )
                    selectedTime = formatted
                    binding.btnPickTime.text = "От $formatted"
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                true
            ).show()
        }

        binding.btnApplyFilters.setOnClickListener {
            loadEvents(mainActivity)
        }

        binding.btnResetFilters.setOnClickListener {
            selectedDate = null
            selectedTime = null
            binding.btnPickDate.text = "Календарь: Все даты"
            binding.btnPickTime.text = "Время: Любое"
            binding.spinnerEventType.setSelection(0)
            binding.spinnerAgeRating.setSelection(0)
            binding.etLocationFilter.text?.clear()
            loadEvents(mainActivity)
        }
    }

    private fun loadEvents(mainActivity: MainActivity) {
        val selectedType = eventTypes.getOrNull(binding.spinnerEventType.selectedItemPosition)
        val typeId = selectedType?.id?.takeIf { it > 0L }
        val selectedAge = binding.spinnerAgeRating.selectedItem?.toString()
        val locationQuery = binding.etLocationFilter.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }

        val filter = EventFilter(
            date = selectedDate,
            timeFrom = selectedTime,
            typeId = typeId,
            ageRating = selectedAge,
            locationQuery = locationQuery
        )

        val events: List<Event> = mainActivity.repository.getFilteredEvents(filter)
        val user = mainActivity.sessionManager.getCurrentUser()
        val favoriteIds = if (user != null) {
            mainActivity.repository.getFavoriteEvents(user.id).map { it.id }.toSet()
        } else {
            emptySet()
        }

        binding.tvEventsCount.text = "Найдено мероприятий: ${events.size}"
        adapter.updateData(events, favoriteIds)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}