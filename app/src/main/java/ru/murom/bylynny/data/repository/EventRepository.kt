package ru.murom.bylynny.data.repository

import android.content.ContentValues
import android.database.Cursor
import ru.murom.bylynny.data.db.DatabaseHelper
import ru.murom.bylynny.model.AboutInfo
import ru.murom.bylynny.model.AdminDashboardStats
import ru.murom.bylynny.model.Event
import ru.murom.bylynny.model.EventRegistration
import ru.murom.bylynny.model.EventStatsItem
import ru.murom.bylynny.model.EventType
import ru.murom.bylynny.model.Review
import ru.murom.bylynny.model.TypeDistributionItem
import ru.murom.bylynny.model.User
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Параметры фильтрации афиши мероприятий на экране «Главное».
 */
data class EventFilter(
    val date: String? = null,
    val timeFrom: String? = null,
    val typeId: Long? = null,
    val ageRating: String? = null,
    val locationQuery: String? = null
)

/**
 * Репозиторий SQL-запросов и бизнес-логики приложения «Былинный.Муром».
 *
 * @property dbHelper Помощник доступа к локальной базе данных SQLite.
 */
class EventRepository(private val dbHelper: DatabaseHelper) {

    private fun nowFormatted(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    }

    // ==================== АФИША И ФИЛЬТРАЦИЯ ====================

    /**
     * Возвращает все доступные типы мероприятий из справочника event_types.
     */
    fun getEventTypes(): List<EventType> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<EventType>()
        db.rawQuery("SELECT id, name FROM event_types ORDER BY id ASC", null).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    EventType(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    )
                )
            }
        }
        return result
    }

    /**
     * Получает список мероприятий с учётом выбранных фильтров по дате, времени,
     * типу, возрастному ограничению и месту проведения.
     */
    fun getFilteredEvents(filter: EventFilter = EventFilter()): List<Event> {
        val db = dbHelper.readableDatabase
        val sql = StringBuilder(
            """
            SELECT e.id, e.title, e.type_id, t.name AS type_name,
                   e.short_description, e.full_description, e.location,
                   e.event_date, e.start_time, e.age_rating, e.price,
                   e.capacity, e.image_key
            FROM events e
            INNER JOIN event_types t ON e.type_id = t.id
            WHERE 1 = 1
            """.trimIndent()
        )
        val args = mutableListOf<String>()

        if (!filter.date.isNullOrBlank()) {
            sql.append(" AND e.event_date = ?")
            args.add(filter.date.trim())
        }
        if (!filter.timeFrom.isNullOrBlank()) {
            sql.append(" AND e.start_time >= ?")
            args.add(filter.timeFrom.trim())
        }
        if (filter.typeId != null && filter.typeId > 0L) {
            sql.append(" AND e.type_id = ?")
            args.add(filter.typeId.toString())
        }
        if (!filter.ageRating.isNullOrBlank() && filter.ageRating != "Все") {
            sql.append(" AND e.age_rating = ?")
            args.add(filter.ageRating.trim())
        }
        if (!filter.locationQuery.isNullOrBlank()) {
            sql.append(" AND LOWER(e.location) LIKE ?")
            args.add("%${filter.locationQuery.trim().lowercase(Locale.getDefault())}%")
        }

        sql.append(" ORDER BY e.event_date ASC, e.start_time ASC")

        val events = mutableListOf<Event>()
        db.rawQuery(sql.toString(), args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                events.add(cursor.toEvent())
            }
        }
        return events
    }

    /**
     * Возвращает детальную информацию о мероприятии по его идентификатору.
     */
    fun getEventById(eventId: Long): Event? {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT e.id, e.title, e.type_id, t.name AS type_name,
                   e.short_description, e.full_description, e.location,
                   e.event_date, e.start_time, e.age_rating, e.price,
                   e.capacity, e.image_key
            FROM events e
            INNER JOIN event_types t ON e.type_id = t.id
            WHERE e.id = ?
        """.trimIndent()
        db.rawQuery(query, arrayOf(eventId.toString())).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toEvent() else null
        }
    }

    // ==================== ПОЛЬЗОВАТЕЛИ И АВТОРИЗАЦИЯ ====================

    /**
     * Регистрирует нового пользователя с ролью USER.
     * Возвращает созданного пользователя или null, если email уже занят.
     */
    fun registerUser(
        firstName: String,
        lastName: String,
        email: String,
        passwordPlain: String
    ): User? {
        val normalizedEmail = email.trim().lowercase(Locale.getDefault())
        if (findUserByEmail(normalizedEmail) != null) {
            return null
        }

        val db = dbHelper.writableDatabase
        val createdAt = nowFormatted()
        val hash = DatabaseHelper.sha256(passwordPlain)

        val id = db.insert(
            "users",
            null,
            ContentValues().apply {
                put("first_name", firstName.trim())
                put("last_name", lastName.trim())
                put("email", normalizedEmail)
                put("password_hash", hash)
                put("role", User.ROLE_USER)
                put("created_at", createdAt)
            }
        )
        if (id == -1L) return null

        return User(
            id = id,
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = normalizedEmail,
            passwordHash = hash,
            role = User.ROLE_USER,
            createdAt = createdAt
        )
    }

    /**
     * Выполняет вход по почте (логину) и паролю.
     */
    fun login(email: String, passwordPlain: String): User? {
        val user = findUserByEmail(email.trim().lowercase(Locale.getDefault())) ?: return null
        val inputHash = DatabaseHelper.sha256(passwordPlain)
        return if (user.passwordHash == inputHash) user else null
    }

    private fun findUserByEmail(email: String): User? {
        val db = dbHelper.readableDatabase
        db.rawQuery(
            """
            SELECT id, first_name, last_name, email, password_hash, role, created_at
            FROM users WHERE LOWER(email) = ?
            """.trimIndent(),
            arrayOf(email.lowercase(Locale.getDefault()))
        ).use { cursor ->
            return if (cursor.moveToFirst()) {
                User(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    firstName = cursor.getString(cursor.getColumnIndexOrThrow("first_name")),
                    lastName = cursor.getString(cursor.getColumnIndexOrThrow("last_name")),
                    email = cursor.getString(cursor.getColumnIndexOrThrow("email")),
                    passwordHash = cursor.getString(cursor.getColumnIndexOrThrow("password_hash")),
                    role = cursor.getString(cursor.getColumnIndexOrThrow("role")),
                    createdAt = cursor.getString(cursor.getColumnIndexOrThrow("created_at"))
                )
            } else {
                null
            }
        }
    }

    // ==================== ИЗБРАННОЕ И РЕГИСТРАЦИИ ====================

    /**
     * Переключает статус «в избранном» для пользователя и события.
     * Возвращает true, если событие теперь в избранном, и false — если удалено.
     */
    fun toggleFavorite(userId: Long, eventId: Long): Boolean {
        val db = dbHelper.writableDatabase
        db.rawQuery(
            "SELECT id FROM favorites WHERE user_id = ? AND event_id = ?",
            arrayOf(userId.toString(), eventId.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) {
                db.delete(
                    "favorites",
                    "user_id = ? AND event_id = ?",
                    arrayOf(userId.toString(), eventId.toString())
                )
                false
            } else {
                db.insert(
                    "favorites",
                    null,
                    ContentValues().apply {
                        put("user_id", userId)
                        put("event_id", eventId)
                        put("created_at", nowFormatted())
                    }
                )
                true
            }
        }
    }

    fun isFavorite(userId: Long, eventId: Long): Boolean {
        val db = dbHelper.readableDatabase
        db.rawQuery(
            "SELECT 1 FROM favorites WHERE user_id = ? AND event_id = ? LIMIT 1",
            arrayOf(userId.toString(), eventId.toString())
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    /**
     * Возвращает избранные мероприятия пользователя для вкладки «Избранное».
     */
    fun getFavoriteEvents(userId: Long): List<Event> {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT e.id, e.title, e.type_id, t.name AS type_name,
                   e.short_description, e.full_description, e.location,
                   e.event_date, e.start_time, e.age_rating, e.price,
                   e.capacity, e.image_key
            FROM favorites f
            INNER JOIN events e ON f.event_id = e.id
            INNER JOIN event_types t ON e.type_id = t.id
            WHERE f.user_id = ?
            ORDER BY e.event_date ASC, e.start_time ASC
        """.trimIndent()
        val list = mutableListOf<Event>()
        db.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toEvent())
            }
        }
        return list
    }

    /**
     * Сохраняет анкету регистрации участника на мероприятие.
     */
    fun registerForEvent(
        eventId: Long,
        userId: Long?,
        fullName: String,
        phone: String,
        email: String
    ): Long {
        val db = dbHelper.writableDatabase
        return db.insert(
            "event_registrations",
            null,
            ContentValues().apply {
                put("event_id", eventId)
                if (userId != null) put("user_id", userId) else putNull("user_id")
                put("full_name", fullName.trim())
                put("phone", phone.trim())
                put("email", email.trim())
                put("registered_at", nowFormatted())
            }
        )
    }

    /**
     * Возвращает мероприятия, на которые зарегистрирован пользователь (вкладка «Мои мероприятия»).
     */
    fun getUserRegisteredEvents(userId: Long): List<Event> {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT DISTINCT e.id, e.title, e.type_id, t.name AS type_name,
                   e.short_description, e.full_description, e.location,
                   e.event_date, e.start_time, e.age_rating, e.price,
                   e.capacity, e.image_key
            FROM event_registrations r
            INNER JOIN events e ON r.event_id = e.id
            INNER JOIN event_types t ON e.type_id = t.id
            WHERE r.user_id = ?
            ORDER BY e.event_date ASC, e.start_time ASC
        """.trimIndent()
        val list = mutableListOf<Event>()
        db.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toEvent())
            }
        }
        return list
    }

    /**
     * Возвращает список анкет зарегистрированных участников для администратора.
     * Если eventId != null — фильтрует по конкретному мероприятию.
     */
    fun getRegistrations(eventId: Long? = null): List<EventRegistration> {
        val db = dbHelper.readableDatabase
        val query = if (eventId != null) {
            """
            SELECT id, event_id, user_id, full_name, phone, email, registered_at
            FROM event_registrations
            WHERE event_id = ?
            ORDER BY id DESC
            """.trimIndent()
        } else {
            """
            SELECT id, event_id, user_id, full_name, phone, email, registered_at
            FROM event_registrations
            ORDER BY id DESC
            """.trimIndent()
        }
        val args = if (eventId != null) arrayOf(eventId.toString()) else null
        val list = mutableListOf<EventRegistration>()
        db.rawQuery(query, args).use { cursor ->
            while (cursor.moveToNext()) {
                val userIdIdx = cursor.getColumnIndexOrThrow("user_id")
                list.add(
                    EventRegistration(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        eventId = cursor.getLong(cursor.getColumnIndexOrThrow("event_id")),
                        userId = if (cursor.isNull(userIdIdx)) null else cursor.getLong(userIdIdx),
                        fullName = cursor.getString(cursor.getColumnIndexOrThrow("full_name")),
                        phone = cursor.getString(cursor.getColumnIndexOrThrow("phone")),
                        email = cursor.getString(cursor.getColumnIndexOrThrow("email")),
                        registeredAt = cursor.getString(cursor.getColumnIndexOrThrow("registered_at"))
                    )
                )
            }
        }
        return list
    }

    // ==================== ОТЗЫВЫ И МОДЕРАЦИЯ ====================

    /**
     * Добавляет отзыв пользователя со статусом PENDING (ожидает модерации администратора).
     * Рейтинг ограничивается диапазоном от 0 до 5.
     */
    fun addReview(eventId: Long, userId: Long, rating: Int, comment: String): Long {
        val safeRating = rating.coerceIn(0, 5)
        val db = dbHelper.writableDatabase
        return db.insert(
            "reviews",
            null,
            ContentValues().apply {
                put("event_id", eventId)
                put("user_id", userId)
                put("rating", safeRating)
                put("comment", comment.trim())
                put("status", Review.STATUS_PENDING)
                put("created_at", nowFormatted())
            }
        )
    }

    /**
     * Возвращает опубликованные отзывы для карточки мероприятия.
     */
    fun getPublishedReviewsForEvent(eventId: Long): List<Review> {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT r.id, r.event_id, e.title AS event_title, r.user_id,
                   (u.first_name || ' ' || u.last_name) AS author_name,
                   r.rating, r.comment, r.status, r.created_at
            FROM reviews r
            INNER JOIN events e ON r.event_id = e.id
            INNER JOIN users u ON r.user_id = u.id
            WHERE r.event_id = ? AND r.status = ?
            ORDER BY r.id DESC
        """.trimIndent()
        val list = mutableListOf<Review>()
        db.rawQuery(query, arrayOf(eventId.toString(), Review.STATUS_PUBLISHED)).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toReview())
            }
        }
        return list
    }

    /**
     * Возвращает все отзывы (включая ожидающие модерации) для кабинета администратора.
     */
    fun getAllReviewsForModeration(): List<Review> {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT r.id, r.event_id, e.title AS event_title, r.user_id,
                   (u.first_name || ' ' || u.last_name) AS author_name,
                   r.rating, r.comment, r.status, r.created_at
            FROM reviews r
            INNER JOIN events e ON r.event_id = e.id
            INNER JOIN users u ON r.user_id = u.id
            ORDER BY CASE WHEN r.status = 'PENDING' THEN 0 ELSE 1 END, r.id DESC
        """.trimIndent()
        val list = mutableListOf<Review>()
        db.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toReview())
            }
        }
        return list
    }

    /**
     * Публикует отзыв после проверки администратором.
     */
    fun publishReview(reviewId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.update(
            "reviews",
            ContentValues().apply { put("status", Review.STATUS_PUBLISHED) },
            "id = ?",
            arrayOf(reviewId.toString())
        )
    }

    /**
     * Удаляет отзыв (например, при отклонении на модерации).
     */
    fun deleteReview(reviewId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete("reviews", "id = ?", arrayOf(reviewId.toString()))
    }

    // ==================== АДМИНИСТРАТОР: CRUD СОБЫТИЙ ====================

    fun createEvent(event: Event): Long {
        val db = dbHelper.writableDatabase
        return db.insert("events", null, event.toContentValues())
    }

    fun updateEvent(event: Event): Int {
        val db = dbHelper.writableDatabase
        return db.update(
            "events",
            event.toContentValues(),
            "id = ?",
            arrayOf(event.id.toString())
        )
    }

    fun deleteEvent(eventId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete("events", "id = ?", arrayOf(eventId.toString()))
    }

    // ==================== РАЗДЕЛ «О НАС» ====================

    fun getAboutInfo(): AboutInfo {
        val db = dbHelper.readableDatabase
        db.rawQuery(
            """
            SELECT id, title, description, contact_name, contact_email, updated_at
            FROM about_info WHERE id = 1
            """.trimIndent(),
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return AboutInfo(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
                    contactName = cursor.getString(cursor.getColumnIndexOrThrow("contact_name")),
                    contactEmail = cursor.getString(cursor.getColumnIndexOrThrow("contact_email")),
                    updatedAt = cursor.getString(cursor.getColumnIndexOrThrow("updated_at"))
                )
            }
        }
        return AboutInfo(
            title = "О проекте «Былинный.Муром»",
            description = "Городская витрина мероприятий Мурома.",
            contactName = "Свистунова Екатерина Михайловна",
            contactEmail = "svistuniva05@mail.ru"
        )
    }

    fun updateAboutInfo(info: AboutInfo): Int {
        val db = dbHelper.writableDatabase
        return db.update(
            "about_info",
            ContentValues().apply {
                put("title", info.title.trim())
                put("description", info.description.trim())
                put("contact_name", info.contactName.trim())
                put("contact_email", info.contactEmail.trim())
                put("updated_at", nowFormatted())
            },
            "id = 1",
            null
        )
    }

    // ==================== СТАТИСТИКА АДМИНИСТРАТОРА ====================

    /**
     * Формирует сводную аналитику для вкладки «Статистика»:
     * регистрации и заполненность мест, топ событий по записям и избранному,
     * средний рейтинг (0–5) и отзывы, распределение по типам и цене.
     */
    fun getAdminDashboardStats(): AdminDashboardStats {
        val db = dbHelper.readableDatabase

        val perEventQuery = """
            SELECT e.id, e.title, t.name AS type_name, e.price, e.capacity,
                   (SELECT COUNT(*) FROM event_registrations r WHERE r.event_id = e.id) AS reg_count,
                   (SELECT COUNT(*) FROM favorites f WHERE f.event_id = e.id) AS fav_count,
                   COALESCE(
                       (SELECT AVG(CAST(rv.rating AS REAL)) FROM reviews rv
                        WHERE rv.event_id = e.id AND rv.status = 'PUBLISHED'),
                       0.0
                   ) AS avg_rating,
                   (SELECT COUNT(*) FROM reviews rv
                    WHERE rv.event_id = e.id AND rv.status = 'PUBLISHED') AS pub_reviews,
                   (SELECT COUNT(*) FROM reviews rv
                    WHERE rv.event_id = e.id AND rv.status = 'PENDING') AS pend_reviews
            FROM events e
            INNER JOIN event_types t ON e.type_id = t.id
            ORDER BY reg_count DESC, e.id ASC
        """.trimIndent()

        val eventStatsList = mutableListOf<EventStatsItem>()
        db.rawQuery(perEventQuery, null).use { cursor ->
            while (cursor.moveToNext()) {
                eventStatsList.add(
                    EventStatsItem(
                        eventId = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        typeName = cursor.getString(cursor.getColumnIndexOrThrow("type_name")),
                        price = cursor.getInt(cursor.getColumnIndexOrThrow("price")),
                        capacity = cursor.getInt(cursor.getColumnIndexOrThrow("capacity")),
                        registeredCount = cursor.getInt(cursor.getColumnIndexOrThrow("reg_count")),
                        favoritesCount = cursor.getInt(cursor.getColumnIndexOrThrow("fav_count")),
                        averageRating = cursor.getDouble(cursor.getColumnIndexOrThrow("avg_rating")),
                        publishedReviewsCount = cursor.getInt(cursor.getColumnIndexOrThrow("pub_reviews")),
                        pendingReviewsCount = cursor.getInt(cursor.getColumnIndexOrThrow("pend_reviews"))
                    )
                )
            }
        }

        val typeDistribution = mutableListOf<TypeDistributionItem>()
        db.rawQuery(
            """
            SELECT t.name AS type_name, COUNT(e.id) AS events_count
            FROM event_types t
            LEFT JOIN events e ON e.type_id = t.id
            GROUP BY t.id, t.name
            ORDER BY events_count DESC, t.name ASC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                typeDistribution.add(
                    TypeDistributionItem(
                        typeName = cursor.getString(cursor.getColumnIndexOrThrow("type_name")),
                        eventsCount = cursor.getInt(cursor.getColumnIndexOrThrow("events_count"))
                    )
                )
            }
        }

        val freeCount = eventStatsList.count { it.price == 0 }
        val paidCount = eventStatsList.count { it.price > 0 }
        val totalRegs = eventStatsList.sumOf { it.registeredCount }
        val totalPubReviews = eventStatsList.sumOf { it.publishedReviewsCount }
        val totalPendReviews = eventStatsList.sumOf { it.pendingReviewsCount }

        return AdminDashboardStats(
            totalEvents = eventStatsList.size,
            freeEventsCount = freeCount,
            paidEventsCount = paidCount,
            totalRegistrations = totalRegs,
            publishedReviewsCount = totalPubReviews,
            pendingReviewsCount = totalPendReviews,
            eventStats = eventStatsList,
            topEventsByRegistrations = eventStatsList
                .sortedByDescending { it.registeredCount }
                .take(5),
            topEventsByFavorites = eventStatsList
                .sortedByDescending { it.favoritesCount }
                .take(5),
            typeDistribution = typeDistribution
        )
    }

    // ==================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ====================

    private fun Event.toContentValues(): ContentValues {
        return ContentValues().apply {
            put("title", title.trim())
            put("type_id", typeId)
            put("short_description", shortDescription.trim())
            put("full_description", fullDescription.trim())
            put("location", location.trim())
            put("event_date", eventDate.trim())
            put("start_time", startTime.trim())
            put("age_rating", ageRating.trim())
            put("price", price)
            put("capacity", capacity)
            if (imageKey != null) put("image_key", imageKey) else putNull("image_key")
        }
    }

    private fun Cursor.toEvent(): Event {
        val imgIdx = getColumnIndexOrThrow("image_key")
        return Event(
            id = getLong(getColumnIndexOrThrow("id")),
            title = getString(getColumnIndexOrThrow("title")),
            typeId = getLong(getColumnIndexOrThrow("type_id")),
            typeName = getString(getColumnIndexOrThrow("type_name")),
            shortDescription = getString(getColumnIndexOrThrow("short_description")),
            fullDescription = getString(getColumnIndexOrThrow("full_description")),
            location = getString(getColumnIndexOrThrow("location")),
            eventDate = getString(getColumnIndexOrThrow("event_date")),
            startTime = getString(getColumnIndexOrThrow("start_time")),
            ageRating = getString(getColumnIndexOrThrow("age_rating")),
            price = getInt(getColumnIndexOrThrow("price")),
            capacity = getInt(getColumnIndexOrThrow("capacity")),
            imageKey = if (isNull(imgIdx)) null else getString(imgIdx)
        )
    }

    private fun Cursor.toReview(): Review {
        return Review(
            id = getLong(getColumnIndexOrThrow("id")),
            eventId = getLong(getColumnIndexOrThrow("event_id")),
            eventTitle = getString(getColumnIndexOrThrow("event_title")),
            userId = getLong(getColumnIndexOrThrow("user_id")),
            authorName = getString(getColumnIndexOrThrow("author_name")),
            rating = getInt(getColumnIndexOrThrow("rating")),
            comment = getString(getColumnIndexOrThrow("comment")),
            status = getString(getColumnIndexOrThrow("status")),
            createdAt = getString(getColumnIndexOrThrow("created_at"))
        )
    }
}