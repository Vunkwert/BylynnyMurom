package ru.murom.bylynny.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.data.repository.EventFilter
import ru.murom.bylynny.databinding.DialogAdminEventFormBinding
import ru.murom.bylynny.databinding.FragmentAdminEventsBinding
import ru.murom.bylynny.databinding.ItemAdminEventBinding
import ru.murom.bylynny.databinding.ItemModerationReviewBinding
import ru.murom.bylynny.model.Event
import ru.murom.bylynny.model.Review
import ru.murom.bylynny.util.ValidationUtils
import java.util.Locale

/**
 * Раздел администратора: создание, редактирование и удаление мероприятий,
 * просмотр анкет зарегистрированных участников и модерация отзывов.
 */
class AdminEventsFragment : Fragment() {

    private var _binding: FragmentAdminEventsBinding? = null
    private val binding get() = _binding!!

    private val ageOptions = listOf("0+", "6+", "12+", "16+", "18+")
    private var showingReviews = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvAdminEvents.layoutManager = LinearLayoutManager(requireContext())
        binding.rvModerationReviews.layoutManager = LinearLayoutManager(requireContext())

        binding.btnAddEvent.setOnClickListener {
            showEventFormDialog(existingEvent = null)
        }

        binding.btnToggleModeration.setOnClickListener {
            showingReviews = !showingReviews
            updateSectionVisibility()
            if (showingReviews) {
                loadReviewsForModeration()
            } else {
                loadEvents()
            }
        }

        updateSectionVisibility()
        loadEvents()
    }

    private fun updateSectionVisibility() {
        if (showingReviews) {
            binding.rvAdminEvents.visibility = View.GONE
            binding.tvAdminEventsEmpty.visibility = View.GONE
            binding.layoutReviewsModeration.visibility = View.VISIBLE
            binding.btnToggleModeration.text = "К событиям"
        } else {
            binding.layoutReviewsModeration.visibility = View.GONE
            binding.btnToggleModeration.text = "Отзывы"
        }
    }

    private fun loadEvents() {
        if (showingReviews) return

        val mainActivity = requireActivity() as MainActivity
        val events = mainActivity.repository.getFilteredEvents(EventFilter())

        if (events.isEmpty()) {
            binding.tvAdminEventsEmpty.visibility = View.VISIBLE
            binding.rvAdminEvents.visibility = View.GONE
        } else {
            binding.tvAdminEventsEmpty.visibility = View.GONE
            binding.rvAdminEvents.visibility = View.VISIBLE
            binding.rvAdminEvents.adapter = AdminEventAdapter(
                items = events,
                onEdit = { event -> showEventFormDialog(event) },
                onViewRegistrations = { event -> showRegistrationsDialog(mainActivity, event) },
                onDelete = { event -> confirmDeleteEvent(mainActivity, event) }
            )
        }
    }

    private fun loadReviewsForModeration() {
        val mainActivity = requireActivity() as MainActivity
        val reviews = mainActivity.repository.getAllReviewsForModeration()

        if (reviews.isEmpty()) {
            binding.tvModerationEmpty.visibility = View.VISIBLE
            binding.rvModerationReviews.visibility = View.GONE
        } else {
            binding.tvModerationEmpty.visibility = View.GONE
            binding.rvModerationReviews.visibility = View.VISIBLE
            binding.rvModerationReviews.adapter = ModerationReviewAdapter(
                items = reviews,
                onPublish = { review ->
                    mainActivity.repository.publishReview(review.id)
                    Toast.makeText(requireContext(), "Отзыв опубликован", Toast.LENGTH_SHORT).show()
                    loadReviewsForModeration()
                },
                onDelete = { review ->
                    mainActivity.repository.deleteReview(review.id)
                    Toast.makeText(requireContext(), "Отзыв удалён", Toast.LENGTH_SHORT).show()
                    loadReviewsForModeration()
                }
            )
        }
    }

    private fun showEventFormDialog(existingEvent: Event?) {
        val mainActivity = requireActivity() as MainActivity
        val types = mainActivity.repository.getEventTypes()
        if (types.isEmpty()) {
            Toast.makeText(requireContext(), "Справочник типов мероприятий пуст", Toast.LENGTH_SHORT).show()
            return
        }

        val formBinding = DialogAdminEventFormBinding.inflate(layoutInflater)
        val typeAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            types.map { it.name }
        )
        formBinding.spinnerEventType.adapter = typeAdapter

        val ageAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            ageOptions
        )
        formBinding.spinnerAgeRating.adapter = ageAdapter

        if (existingEvent != null) {
            formBinding.etEventTitle.setText(existingEvent.title)
            val typeIdx = types.indexOfFirst { it.id == existingEvent.typeId }.coerceAtLeast(0)
            formBinding.spinnerEventType.setSelection(typeIdx)
            val ageIdx = ageOptions.indexOf(existingEvent.ageRating).coerceAtLeast(0)
            formBinding.spinnerAgeRating.setSelection(ageIdx)
            formBinding.etShortDesc.setText(existingEvent.shortDescription)
            formBinding.etFullDesc.setText(existingEvent.fullDescription)
            formBinding.etLocation.setText(existingEvent.location)
            formBinding.etEventDate.setText(existingEvent.eventDate)
            formBinding.etStartTime.setText(existingEvent.startTime)
            formBinding.etPrice.setText(existingEvent.price.toString())
            formBinding.etCapacity.setText(existingEvent.capacity.toString())
        } else {
            formBinding.etPrice.setText("0")
            formBinding.etCapacity.setText("0")
        }

        val dialogTitle = if (existingEvent == null) "Новое мероприятие" else "Редактирование мероприятия"

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(dialogTitle)
            .setView(formBinding.root)
            .setPositiveButton("Сохранить", null)
            .setNegativeButton("Отмена", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val title = formBinding.etEventTitle.text?.toString().orEmpty().trim()
                val shortDesc = formBinding.etShortDesc.text?.toString().orEmpty().trim()
                val fullDesc = formBinding.etFullDesc.text?.toString().orEmpty().trim()
                val location = formBinding.etLocation.text?.toString().orEmpty().trim()
                val eventDate = formBinding.etEventDate.text?.toString().orEmpty().trim()
                val startTime = formBinding.etStartTime.text?.toString().orEmpty().trim()
                val priceRaw = formBinding.etPrice.text?.toString().orEmpty().trim()
                val capacityRaw = formBinding.etCapacity.text?.toString().orEmpty().trim()

                if (!validateEventForm(
                        formBinding = formBinding,
                        title = title,
                        location = location,
                        eventDate = eventDate,
                        startTime = startTime,
                        priceRaw = priceRaw,
                        capacityRaw = capacityRaw
                    )
                ) {
                    return@setOnClickListener
                }

                val price = if (priceRaw.isEmpty()) 0 else priceRaw.toInt()
                val capacity = if (capacityRaw.isEmpty()) 0 else capacityRaw.toInt()
                val selectedType = types[formBinding.spinnerEventType.selectedItemPosition.coerceAtLeast(0)]
                val selectedAge = ageOptions[formBinding.spinnerAgeRating.selectedItemPosition.coerceAtLeast(0)]
                val resolvedImageKey = existingEvent?.imageKey ?: defaultImageKeyForType(selectedType.name)

                val eventModel = Event(
                    id = existingEvent?.id ?: 0L,
                    title = title,
                    typeId = selectedType.id,
                    typeName = selectedType.name,
                    shortDescription = if (shortDesc.isBlank()) title else shortDesc,
                    fullDescription = if (fullDesc.isBlank()) shortDesc.ifBlank { title } else fullDesc,
                    location = location,
                    eventDate = eventDate,
                    startTime = startTime,
                    ageRating = selectedAge,
                    price = price,
                    capacity = capacity,
                    imageKey = resolvedImageKey
                )

                if (existingEvent == null) {
                    mainActivity.repository.createEvent(eventModel)
                    Toast.makeText(requireContext(), "Мероприятие создано", Toast.LENGTH_SHORT).show()
                } else {
                    mainActivity.repository.updateEvent(eventModel)
                    Toast.makeText(requireContext(), "Мероприятие обновлено", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
                loadEvents()
            }
        }

        dialog.show()
    }

    private fun validateEventForm(
        formBinding: DialogAdminEventFormBinding,
        title: String,
        location: String,
        eventDate: String,
        startTime: String,
        priceRaw: String,
        capacityRaw: String
    ): Boolean {
        formBinding.etEventTitle.error = null
        formBinding.etLocation.error = null
        formBinding.etEventDate.error = null
        formBinding.etStartTime.error = null
        formBinding.etPrice.error = null
        formBinding.etCapacity.error = null

        if (title.isEmpty()) {
            formBinding.etEventTitle.error = "Введите название мероприятия"
            Toast.makeText(requireContext(), "Введите название мероприятия", Toast.LENGTH_SHORT).show()
            return false
        }

        if (title.length < 2) {
            formBinding.etEventTitle.error = "Слишком короткое название"
            Toast.makeText(requireContext(), "Название должно быть не короче 2 символов", Toast.LENGTH_SHORT).show()
            return false
        }

        if (location.isEmpty()) {
            formBinding.etLocation.error = "Укажите место проведения"
            Toast.makeText(requireContext(), "Укажите место проведения", Toast.LENGTH_SHORT).show()
            return false
        }

        if (eventDate.isEmpty()) {
            formBinding.etEventDate.error = "Укажите дату (ГГГГ-ММ-ДД)"
            Toast.makeText(requireContext(), "Укажите дату мероприятия", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidIsoDate(eventDate)) {
            formBinding.etEventDate.error = "Формат: ГГГГ-ММ-ДД (например, 2026-12-20)"
            Toast.makeText(requireContext(), "Введите корректную дату в формате ГГГГ-ММ-ДД", Toast.LENGTH_SHORT).show()
            return false
        }

        if (startTime.isEmpty()) {
            formBinding.etStartTime.error = "Укажите время начала (ЧЧ:ММ)"
            Toast.makeText(requireContext(), "Укажите время начала мероприятия", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidTimeHm(startTime)) {
            formBinding.etStartTime.error = "Формат: ЧЧ:ММ (например, 14:00)"
            Toast.makeText(requireContext(), "Введите корректное время в формате ЧЧ:ММ", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidNonNegativeInt(priceRaw)) {
            formBinding.etPrice.error = "Введите неотрицательное число"
            Toast.makeText(requireContext(), "Цена должна быть числом 0 или больше", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidNonNegativeInt(capacityRaw)) {
            formBinding.etCapacity.error = "Введите неотрицательное число"
            Toast.makeText(requireContext(), "Лимит мест должен быть числом 0 или больше", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun defaultImageKeyForType(typeName: String): String {
        val normalized = typeName.lowercase(Locale.getDefault())
        return when {
            "фестивал" in normalized || "былин" in normalized -> "event_bylina"
            "экскурс" in normalized -> "event_tour"
            "концерт" in normalized -> "event_concert"
            "выстав" in normalized -> "event_exhibition"
            "мастер" in normalized -> "event_workshop"
            "ярмарк" in normalized -> "event_fair"
            "лекц" in normalized -> "event_lecture"
            else -> "event_bylina"
        }
    }

    private fun showRegistrationsDialog(mainActivity: MainActivity, event: Event) {
        val regs = mainActivity.repository.getRegistrations(event.id)
        val message = if (regs.isEmpty()) {
            "На это мероприятие пока нет заявок."
        } else {
            regs.joinToString("\n\n") { reg ->
                "• ${reg.fullName}\nТел.: ${reg.phone} | Email: ${reg.email}\nДата заявки: ${reg.registeredAt}"
            }
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Заявки: ${event.title} (${regs.size})")
            .setMessage(message)
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun confirmDeleteEvent(mainActivity: MainActivity, event: Event) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удалить мероприятие?")
            .setMessage("Удалить «${event.title}»?")
            .setPositiveButton("Удалить") { _, _ ->
                mainActivity.repository.deleteEvent(event.id)
                Toast.makeText(requireContext(), "Мероприятие удалено", Toast.LENGTH_SHORT).show()
                loadEvents()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class AdminEventAdapter(
        private val items: List<Event>,
        private val onEdit: (Event) -> Unit,
        private val onViewRegistrations: (Event) -> Unit,
        private val onDelete: (Event) -> Unit
    ) : RecyclerView.Adapter<AdminEventAdapter.AdminEventViewHolder>() {

        inner class AdminEventViewHolder(val binding: ItemAdminEventBinding) :
            RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminEventViewHolder {
            val binding = ItemAdminEventBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return AdminEventViewHolder(binding)
        }

        override fun onBindViewHolder(holder: AdminEventViewHolder, position: Int) {
            val event = items[position]
            val priceText = if (event.price == 0) "Бесплатно" else "${event.price} ₽"
            holder.binding.tvAdminEventTitle.text = "${event.title} (${event.ageRating})"
            holder.binding.tvAdminEventMeta.text =
                "${event.typeName} • ${event.eventDate} ${event.startTime} • ${event.location} • $priceText"

            holder.binding.btnEditEvent.setOnClickListener { onEdit(event) }
            holder.binding.btnViewRegistrations.setOnClickListener { onViewRegistrations(event) }
            holder.binding.btnDeleteEvent.setOnClickListener { onDelete(event) }
        }

        override fun getItemCount(): Int = items.size
    }

    private class ModerationReviewAdapter(
        private val items: List<Review>,
        private val onPublish: (Review) -> Unit,
        private val onDelete: (Review) -> Unit
    ) : RecyclerView.Adapter<ModerationReviewAdapter.ModerationReviewViewHolder>() {

        inner class ModerationReviewViewHolder(val binding: ItemModerationReviewBinding) :
            RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModerationReviewViewHolder {
            val binding = ItemModerationReviewBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ModerationReviewViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ModerationReviewViewHolder, position: Int) {
            val review = items[position]
            val statusLabel = if (review.status == Review.STATUS_PUBLISHED) "Опубликован" else "На проверке"
            with(holder.binding) {
                tvReviewEventAndStatus.text = "${review.eventTitle} • $statusLabel"
                tvReviewAuthorAndRating.text = "${review.authorName} • Оценка: ${review.rating}/5 • ${review.createdAt}"
                tvReviewComment.text = review.comment

                btnPublishReview.visibility =
                    if (review.status == Review.STATUS_PUBLISHED) View.GONE else View.VISIBLE
                btnPublishReview.setOnClickListener { onPublish(review) }
                btnDeleteReview.setOnClickListener { onDelete(review) }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}