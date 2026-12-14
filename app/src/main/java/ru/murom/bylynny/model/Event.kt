package ru.murom.bylynny.model

/**
 * Модель городского мероприятия для витрины «Былинный.Муром».
 *
 * @property id Уникальный идентификатор события.
 * @property title Название мероприятия.
 * @property typeId Идентификатор типа события из таблицы event_types.
 * @property typeName Название типа (подставляется при JOIN-запросе).
 * @property shortDescription Краткое описание (что за мероприятие, когда и где проходит).
 * @property fullDescription Полное описание программы мероприятия.
 * @property location Площадка или адрес в городе Муроме.
 * @property eventDate Дата проведения в формате ГГГГ-ММ-ДД.
 * @property startTime Время начала в формате ЧЧ:ММ.
 * @property ageRating Возрастное ограничение (например, «0+», «6+», «12+», «16+», «18+»).
 * @property price Стоимость билета в рублях (0 — бесплатно).
 * @property capacity Лимит участников (0 — мест без лимита).
 * @property imageKey Ключ изображения в ресурсах приложения.
 */
data class Event(
    val id: Long = 0,
    val title: String,
    val typeId: Long,
    val typeName: String = "",
    val shortDescription: String,
    val fullDescription: String,
    val location: String,
    val eventDate: String,
    val startTime: String,
    val ageRating: String = "0+",
    val price: Int = 0,
    val capacity: Int = 0,
    val imageKey: String? = null
)