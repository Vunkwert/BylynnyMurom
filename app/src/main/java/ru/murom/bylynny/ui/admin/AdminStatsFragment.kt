package ru.murom.bylynny.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.databinding.FragmentAdminStatsBinding
import java.util.Locale

/**
 * Экран статистики администратора: сводные метрики, топы событий,
 * распределение по типам и показатели по каждому мероприятию.
 */
class AdminStatsFragment : Fragment() {

    private var _binding: FragmentAdminStatsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity
        val stats = mainActivity.repository.getAdminDashboardStats()

        binding.tvSummaryStats.text = """
            Всего мероприятий: ${stats.totalEvents} (бесплатных: ${stats.freeEventsCount}, платных: ${stats.paidEventsCount})
            Всего регистраций: ${stats.totalRegistrations}
            Отзывов опубликовано: ${stats.publishedReviewsCount} | На модерации: ${stats.pendingReviewsCount}
        """.trimIndent()

        val topRegsText = if (stats.topEventsByRegistrations.isEmpty()) {
            "Нет данных по регистрациям"
        } else {
            stats.topEventsByRegistrations.joinToString("\n") {
                "• ${it.title} — ${it.registeredCount} заявок"
            }
        }

        val topFavsText = if (stats.topEventsByFavorites.isEmpty()) {
            "Нет данных по избранному"
        } else {
            stats.topEventsByFavorites.joinToString("\n") {
                "• ${it.title} — ${it.favoritesCount} в избранном"
            }
        }

        binding.tvTopStats.text = "По регистрациям:\n$topRegsText\n\nПо избранному:\n$topFavsText"

        val typesBlock = stats.typeDistribution.joinToString("\n") {
            "• ${it.typeName}: ${it.eventsCount}"
        }

        val perEventBlock = stats.eventStats.joinToString("\n\n") { item ->
            val capText = if (item.capacity > 0) "${item.registeredCount}/${item.capacity}" else "${item.registeredCount}"
            val ratingFormatted = String.format(Locale.getDefault(), "%.1f", item.averageRating)
            "• ${item.title} (${item.typeName})\nМеста/заявки: $capText • Избранное: ${item.favoritesCount} • Рейтинг: $ratingFormatted/5 (${item.publishedReviewsCount} отз., ${item.pendingReviewsCount} ожид.)"
        }

        binding.tvDetailedStats.text = "По типам мероприятий:\n$typesBlock\n\nПо событиям:\n$perEventBlock"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}