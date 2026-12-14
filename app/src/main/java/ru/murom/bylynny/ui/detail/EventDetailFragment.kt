package ru.murom.bylynny.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.databinding.DialogEventRegistrationBinding
import ru.murom.bylynny.databinding.FragmentEventDetailBinding
import ru.murom.bylynny.model.Event
import ru.murom.bylynny.util.ValidationUtils

/**
 * Детальный экран мероприятия: полное описание, цена, время, место,
 * регистрация участника с анкетой и отзывы с рейтингом от 0 до 5.
 */
class EventDetailFragment : Fragment() {

    private var _binding: FragmentEventDetailBinding? = null
    private val binding get() = _binding!!

    private var eventId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        eventId = arguments?.getLong(ARG_EVENT_ID, -1L) ?: -1L
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEventDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity
        val event = mainActivity.repository.getEventById(eventId)
        if (event == null) {
            Toast.makeText(requireContext(), "Мероприятие не найдено", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
            return
        }

        mainActivity.binding.topAppBar.title = event.title
        bindEventDetails(event)
        setupRegistrationButton(mainActivity, event)
        setupReviewForm(mainActivity, event)
        loadPublishedReviews(mainActivity, event.id)
    }

    private fun bindEventDetails(event: Event) {
        val context = requireContext()
        val key = event.imageKey?.trim().orEmpty()
        val resId = if (key.isNotEmpty()) {
            resources.getIdentifier(key, "drawable", context.packageName)
        } else {
            0
        }

        if (resId != 0) {
            binding.ivDetailPhoto.setImageResource(resId)
        } else {
            binding.ivDetailPhoto.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        val priceText = if (event.price == 0) "Бесплатно" else "${event.price} ₽"
        val capacityText = if (event.capacity == 0) "мест без лимита" else "лимит: ${event.capacity} чел."

        binding.tvDetailTypeAndAge.text = "${event.typeName} • ${event.ageRating}"
        binding.tvDetailTitle.text = event.title
        binding.tvDetailMeta.text =
            "Дата: ${event.eventDate} • Начало: ${event.startTime}\n" +
                    "Место: ${event.location}\n" +
                    "Стоимость: $priceText ($capacityText)"
        binding.tvDetailFullDesc.text = event.fullDescription
    }

    private fun setupRegistrationButton(mainActivity: MainActivity, event: Event) {
        binding.btnRegisterForEvent.setOnClickListener {
            showRegistrationDialog(mainActivity, event)
        }
    }

    private fun showRegistrationDialog(mainActivity: MainActivity, event: Event) {
        val dialogBinding = DialogEventRegistrationBinding.inflate(layoutInflater)
        val currentUser = mainActivity.sessionManager.getCurrentUser()

        if (currentUser != null) {
            val fullName = "${currentUser.lastName} ${currentUser.firstName}".trim()
            dialogBinding.etRegFullName.setText(fullName)
            dialogBinding.etRegEmail.setText(currentUser.email)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Регистрация: ${event.title}")
            .setView(dialogBinding.root)
            .setPositiveButton("Отправить анкету", null)
            .setNegativeButton("Отмена", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val fullName = dialogBinding.etRegFullName.text?.toString().orEmpty().trim()
                val phone = dialogBinding.etRegPhone.text?.toString().orEmpty().trim()
                val email = dialogBinding.etRegEmail.text?.toString().orEmpty().trim().lowercase()

                if (!validateRegistrationForm(dialogBinding, fullName, phone, email)) {
                    return@setOnClickListener
                }

                val rowId = mainActivity.repository.registerForEvent(
                    eventId = event.id,
                    userId = currentUser?.id,
                    fullName = fullName,
                    phone = phone,
                    email = email
                )

                if (rowId != -1L) {
                    dialog.dismiss()
                    Toast.makeText(
                        requireContext(),
                        "Вы зарегистрированы на мероприятие! Анкета передана администратору.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Не удалось сохранить регистрацию",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        dialog.show()
    }

    private fun validateRegistrationForm(
        dialogBinding: DialogEventRegistrationBinding,
        fullName: String,
        phone: String,
        email: String
    ): Boolean {
        dialogBinding.etRegFullName.error = null
        dialogBinding.etRegPhone.error = null
        dialogBinding.etRegEmail.error = null

        if (fullName.isEmpty()) {
            dialogBinding.etRegFullName.error = "Введите ФИО"
            Toast.makeText(requireContext(), "Введите ФИО", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidRussianName(fullName)) {
            dialogBinding.etRegFullName.error = "ФИО должно содержать только русские буквы"
            Toast.makeText(requireContext(), "ФИО должно содержать только русские буквы", Toast.LENGTH_SHORT).show()
            return false
        }

        if (phone.isEmpty()) {
            dialogBinding.etRegPhone.error = "Введите номер телефона"
            Toast.makeText(requireContext(), "Введите номер телефона", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidRussianPhone(phone)) {
            dialogBinding.etRegPhone.error = "Формат: 11 цифр, начинается с 7 или 8"
            Toast.makeText(
                requireContext(),
                "Введите корректный номер телефона (11 цифр, начиная с 7 или 8)",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        if (email.isEmpty()) {
            dialogBinding.etRegEmail.error = "Введите электронную почту"
            Toast.makeText(requireContext(), "Введите электронную почту", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidEmail(email)) {
            dialogBinding.etRegEmail.error = "Некорректный формат почты"
            Toast.makeText(requireContext(), "Введите корректный адрес электронной почты", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun setupReviewForm(mainActivity: MainActivity, event: Event) {
        val currentUser = mainActivity.sessionManager.getCurrentUser()

        binding.ratingBarReview.setOnRatingBarChangeListener { _, rating, _ ->
            val intRating = rating.toInt().coerceIn(0, 5)
            binding.tvRatingValue.text = "Оценка: $intRating из 5"
        }

        if (currentUser == null) {
            binding.tvReviewHint.text =
                "Оставлять отзывы могут только зарегистрированные пользователи. Войдите или создайте аккаунт во вкладке «Войти»."
            binding.btnSubmitReview.isEnabled = false
            return
        }

        binding.btnSubmitReview.isEnabled = true
        binding.btnSubmitReview.setOnClickListener {
            val rating = binding.ratingBarReview.rating.toInt().coerceIn(0, 5)
            val comment = binding.etReviewComment.text?.toString().orEmpty().trim()

            if (comment.isBlank()) {
                Toast.makeText(requireContext(), "Введите текст отзыва", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            mainActivity.repository.addReview(
                eventId = event.id,
                userId = currentUser.id,
                rating = rating,
                comment = comment
            )
            binding.etReviewComment.text?.clear()
            binding.ratingBarReview.rating = 5f
            binding.tvRatingValue.text = "Оценка: 5 из 5"

            Toast.makeText(
                requireContext(),
                "Отзыв отправлен на модерацию администратору",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun loadPublishedReviews(mainActivity: MainActivity, targetEventId: Long) {
        val reviews = mainActivity.repository.getPublishedReviewsForEvent(targetEventId)
        binding.reviewsContainer.removeAllViews()

        if (reviews.isEmpty()) {
            binding.reviewsContainer.addView(
                TextView(requireContext()).apply {
                    text = "Опубликованных отзывов пока нет."
                    textSize = 14f
                }
            )
            return
        }

        for (review in reviews) {
            val card = MaterialCardView(requireContext()).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                radius = 10f
                cardElevation = 2f
                val lp = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10 }
                layoutParams = lp
            }

            val tv = TextView(requireContext()).apply {
                setPadding(12, 12, 12, 12)
                text = "${review.authorName} • Оценка: ${review.rating}/5 (${review.createdAt})\n${review.comment}"
                textSize = 14f
            }
            card.addView(tv)
            binding.reviewsContainer.addView(card)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_EVENT_ID = "arg_event_id"

        fun newInstance(eventId: Long): EventDetailFragment {
            return EventDetailFragment().apply {
                arguments = Bundle().apply {
                    putLong(ARG_EVENT_ID, eventId)
                }
            }
        }
    }
}