package ru.murom.bylynny.model

/**
 * Статистика по конкретному мероприятию (регистрации, лимит мест, рейтинг и отзывы).
 */
data class EventStatsItem(
    val eventId: Long,
    val title: String,
    val typeName: String,
    val price: Int,
    val capacity: Int,
    val registeredCount: Int,
    val favoritesCount: Int,
    val averageRating: Double,
    val publishedReviewsCount: Int,
    val pendingReviewsCount: Int
)

/**
 * Распределение мероприятий по типам.
 */
data class TypeDistributionItem(
    val typeName: String,
    val eventsCount: Int
)

/**
 * Сводная статистика витрины для вкладки «Статистика» администратора.
 */
data class AdminDashboardStats(
    val totalEvents: Int,
    val freeEventsCount: Int,
    val paidEventsCount: Int,
    val totalRegistrations: Int,
    val publishedReviewsCount: Int,
    val pendingReviewsCount: Int,
    val eventStats: List<EventStatsItem>,
    val topEventsByRegistrations: List<EventStatsItem>,
    val topEventsByFavorites: List<EventStatsItem>,
    val typeDistribution: List<TypeDistributionItem>
)