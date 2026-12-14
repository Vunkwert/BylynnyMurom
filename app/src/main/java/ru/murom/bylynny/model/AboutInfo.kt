package ru.murom.bylynny.model

/**
 * Информация о проекте «Былинный.Муром», редактируемая администратором.
 *
 * @property id Идентификатор записи.
 * @property title Заголовок раздела.
 * @property description Суть и описание проекта.
 * @property contactName Контактное лицо поддержки.
 * @property contactEmail Электронная почта поддержки.
 * @property updatedAt Дата последнего обновления.
 */
data class AboutInfo(
    val id: Long = 1,
    val title: String,
    val description: String,
    val contactName: String,
    val contactEmail: String,
    val updatedAt: String = ""
)