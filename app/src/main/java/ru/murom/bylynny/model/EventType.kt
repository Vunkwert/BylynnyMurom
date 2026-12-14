package ru.murom.bylynny.model

/**
 * Справочник типов городских мероприятий Мурома.
 *
 * @property id Уникальный идентификатор типа в базе данных.
 * @property name Название типа мероприятия (например, «Фестиваль», «Экскурсия», «Концерт»).
 */
data class EventType(
    val id: Long,
    val name: String
)