package ru.murom.bylynny.model

/**
 * Отзыв пользователя о мероприятии с оценкой от 0 до 5 звёзд и статусом модерации.
 *
 * @property id Уникальный идентификатор отзыва.
 * @property eventId Идентификатор мероприятия.
 * @property eventTitle Название мероприятия (удобно для кабинета администратора).
 * @property userId Идентификатор автора отзыва.
 * @property authorName Имя и фамилия автора отзыва.
 * @property rating Оценка от 0 до 5.
 * @property comment Текст отзыва.
 * @property status Статус модерации («PENDING» — на модерации, «PUBLISHED» — опубликован).
 * @property createdAt Дата и время создания отзыва.
 */
data class Review(
    val id: Long = 0,
    val eventId: Long,
    val eventTitle: String = "",
    val userId: Long,
    val authorName: String = "",
    val rating: Int,
    val comment: String,
    val status: String = STATUS_PENDING,
    val createdAt: String = ""
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_PUBLISHED = "PUBLISHED"
    }
}