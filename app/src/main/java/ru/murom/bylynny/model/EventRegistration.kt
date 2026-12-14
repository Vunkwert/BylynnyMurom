package ru.murom.bylynny.model

/**
 * Анкета регистрации участника на выбранное мероприятие.
 *
 * @property id Уникальный идентификатор записи.
 * @property eventId Идентификатор мероприятия.
 * @property userId Идентификатор авторизованного пользователя (если вошёл в аккаунт).
 * @property fullName ФИО участника.
 * @property phone Номер телефона участника.
 * @property email Электронная почта участника.
 * @property registeredAt Дата и время оформления регистрации.
 */
data class EventRegistration(
    val id: Long = 0,
    val eventId: Long,
    val userId: Long? = null,
    val fullName: String,
    val phone: String,
    val email: String,
    val registeredAt: String = ""
)