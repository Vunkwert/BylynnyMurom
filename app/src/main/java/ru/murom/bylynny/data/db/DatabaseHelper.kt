package ru.murom.bylynny.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import ru.murom.bylynny.model.Review
import ru.murom.bylynny.model.User
import java.security.MessageDigest

/**
 * Управляет созданием и обновлением локальной базы данных SQLite
 * для мобильного приложения «Былинный.Муром».
 *
 * @param context Контекст приложения.
 */
class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
                created_at TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE event_types (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                type_id INTEGER NOT NULL,
                short_description TEXT NOT NULL,
                full_description TEXT NOT NULL,
                location TEXT NOT NULL,
                event_date TEXT NOT NULL,
                start_time TEXT NOT NULL,
                age_rating TEXT NOT NULL DEFAULT '0+',
                price INTEGER NOT NULL DEFAULT 0 CHECK (price >= 0),
                capacity INTEGER NOT NULL DEFAULT 0 CHECK (capacity >= 0),
                image_key TEXT,
                FOREIGN KEY (type_id) REFERENCES event_types(id)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE favorites (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                event_id INTEGER NOT NULL,
                created_at TEXT NOT NULL,
                UNIQUE (user_id, event_id),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE event_registrations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_id INTEGER NOT NULL,
                user_id INTEGER,
                full_name TEXT NOT NULL,
                phone TEXT NOT NULL,
                email TEXT NOT NULL,
                registered_at TEXT NOT NULL,
                FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE reviews (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_id INTEGER NOT NULL,
                user_id INTEGER NOT NULL,
                rating INTEGER NOT NULL CHECK (rating BETWEEN 0 AND 5),
                comment TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PUBLISHED')),
                created_at TEXT NOT NULL,
                FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE about_info (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                contact_name TEXT NOT NULL,
                contact_email TEXT NOT NULL,
                updated_at TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_events_date_type ON events(event_date, type_id)")
        db.execSQL("CREATE INDEX idx_registrations_event ON event_registrations(event_id)")
        db.execSQL("CREATE INDEX idx_reviews_event_status ON reviews(event_id, status)")
        db.execSQL("CREATE INDEX idx_favorites_user ON favorites(user_id)")

        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS reviews")
        db.execSQL("DROP TABLE IF EXISTS event_registrations")
        db.execSQL("DROP TABLE IF EXISTS favorites")
        db.execSQL("DROP TABLE IF EXISTS events")
        db.execSQL("DROP TABLE IF EXISTS event_types")
        db.execSQL("DROP TABLE IF EXISTS users")
        db.execSQL("DROP TABLE IF EXISTS about_info")
        onCreate(db)
    }

    /**
     * Заполняет базу начальными типами событий, учётными записями,
     * афишей Мурома, примерами регистраций/отзывов и разделом «О нас».
     */
    private fun seedInitialData(db: SQLiteDatabase) {
        val types = listOf(
            "Фестиваль",
            "Экскурсия",
            "Концерт",
            "Выставка",
            "Мастер-класс",
            "Ярмарка"
        )
        for (typeName in types) {
            db.insert("event_types", null, ContentValues().apply {
                put("name", typeName)
            })
        }

        // Администратор и обычный пользователь
        val adminId = insertSeedUser(
            db = db,
            firstName = "Екатерина",
            lastName = "Свистунова",
            email = "admin@murom.ru",
            passwordPlain = "admin123",
            role = User.ROLE_ADMIN
        )
        val userId = insertSeedUser(
            db = db,
            firstName = "Анна",
            lastName = "Белякова",
            email = "user@murom.ru",
            passwordPlain = "user123",
            role = User.ROLE_USER
        )

        // События в Муроме (все типы 1..6, все возрасты 0+..18+, разные даты для календаря)
        val event1Id = insertSeedEvent(
            db = db,
            title = "Былинный фестиваль «Илья Муромец»",
            typeId = 1L,
            shortDescription = "06.12.2026 в 12:00 • Окский парк — богатырские состязания и фолк-программа.",
            fullDescription = "Праздничная программа с участием клубов исторической реконструкции, выступлениями народных коллективов, тематическими площадками и конкурсами для гостей города.",
            location = "Окский парк, г. Муром",
            eventDate = "2026-12-06",
            startTime = "12:00",
            ageRating = "0+",
            price = 0,
            capacity = 150,
            imageKey = "event_bylina"
        )

        val event2Id = insertSeedEvent(
            db = db,
            title = "Экскурсия «Древний Муром и святыни города»",
            typeId = 2L,
            shortDescription = "08.12.2026 в 14:00 • пл. Крещения — прогулка по историческому центру.",
            fullDescription = "Авторская пешеходная экскурсия по знаковым местам древнего Мурома с рассказом об истории города, архитектуре и местных преданиях.",
            location = "площадь Крещения, г. Муром",
            eventDate = "2026-12-08",
            startTime = "14:00",
            ageRating = "6+",
            price = 500,
            capacity = 25,
            imageKey = "event_tour"
        )

        val event3Id = insertSeedEvent(
            db = db,
            title = "Вечер хоровой и народной музыки",
            typeId = 3L,
            shortDescription = "09.12.2026 в 18:00 • ДК им. 1100-летия Мурома — живой концерт.",
            fullDescription = "Концертная программа хоровых ансамблей и солистов, посвящённая традиционной и современной музыкальной культуре Владимирского края.",
            location = "ул. Ленина, 3, г. Муром",
            eventDate = "2026-12-09",
            startTime = "18:00",
            ageRating = "12+",
            price = 350,
            capacity = 120,
            imageKey = "event_concert"
        )

        val event4Id = insertSeedEvent(
            db = db,
            title = "Выставка «Муромская старина и ремёсла Оки»",
            typeId = 4L,
            shortDescription = "11.12.2026 в 11:00 • Муромский историко-художественный музей — экспозиция.",
            fullDescription = "Тематическая выставка предметов быта, старинных открыток, костюмов и работ местных мастеров, отражающая уклад жизни на берегах Оки.",
            location = "ул. Первомайская, 6, г. Муром",
            eventDate = "2026-12-11",
            startTime = "11:00",
            ageRating = "0+",
            price = 250,
            capacity = 60,
            imageKey = "event_exhibition"
        )

        val event5Id = insertSeedEvent(
            db = db,
            title = "Мастер-класс по муромскому прянику и росписи",
            typeId = 5L,
            shortDescription = "12.12.2026 в 15:00 • Арт-пространство «Слобода» — практическое занятие.",
            fullDescription = "Участники познакомятся с традициями выпечки и глазурной росписи пряников, замесят тесто и оформят собственный сувенир.",
            location = "ул. Московская, 24, г. Муром",
            eventDate = "2026-12-12",
            startTime = "15:00",
            ageRating = "6+",
            price = 650,
            capacity = 18,
            imageKey = "event_workshop"
        )

        val event6Id = insertSeedEvent(
            db = db,
            title = "Зимняя ярмарка мастеров «Сказки Мурома»",
            typeId = 6L,
            shortDescription = "15.12.2026 в 13:00 • Набережная Оки — ремесленные ряды и горячий сбитень.",
            fullDescription = "Городская ярмарка с изделиями из керамики, дерева и шерсти, локальными угощениями, уличными играми и фотозонами.",
            location = "Набережная реки Оки, г. Муром",
            eventDate = "2026-12-15",
            startTime = "13:00",
            ageRating = "0+",
            price = 0,
            capacity = 0,
            imageKey = "event_fair"
        )

        val event7Id = insertSeedEvent(
            db = db,
            title = "Исторический лекторий «Тайны муромских летописей»",
            typeId = 4L,
            shortDescription = "18.12.2026 в 17:30 • Центральная библиотека — вечерняя встреча.",
            fullDescription = "Разбор редких хроник, археологических находок и городских легенд с обсуждением источников и открытой сессией вопросов.",
            location = "ул. Льва Толстого, 21, г. Муром",
            eventDate = "2026-12-18",
            startTime = "17:30",
            ageRating = "16+",
            price = 0,
            capacity = 45,
            imageKey = "event_lecture"
        )

        val event8Id = insertSeedEvent(
            db = db,
            title = "Ночной акустический квартирник у Оки",
            typeId = 3L,
            shortDescription = "20.12.2026 в 20:00 • Лофт «Кузница» — авторская музыка и поэзия.",
            fullDescription = "Камерный вечер живой акустики, авторских песен и современных чтений в уютном пространстве для взрослой аудитории.",
            location = "ул. Красноармейская, 14, г. Муром",
            eventDate = "2026-12-20",
            startTime = "20:00",
            ageRating = "18+",
            price = 700,
            capacity = 40,
            imageKey = "event_concert_night"
        )
        // Пример регистрации и избранного
        db.insert("favorites", null, ContentValues().apply {
            put("user_id", userId)
            put("event_id", event1Id)
            put("created_at", "2026-12-01 12:00")
        })

        db.insert("event_registrations", null, ContentValues().apply {
            put("event_id", event1Id)
            put("user_id", userId)
            put("full_name", "Белякова Анна Сергеевна")
            put("phone", "+7 (900) 555-12-34")
            put("email", "user@murom.ru")
            put("registered_at", "2026-12-01 12:05")
        })

        // Опубликованный отзыв и отзыв на модерации
        db.insert("reviews", null, ContentValues().apply {
            put("event_id", event1Id)
            put("user_id", userId)
            put("rating", 5)
            put("comment", "Очень атмосферное событие для всей семьи, ждём программу в Окском парке!")
            put("status", Review.STATUS_PUBLISHED)
            put("created_at", "2026-12-01 12:10")
        })

        db.insert("reviews", null, ContentValues().apply {
            put("event_id", event2Id)
            put("user_id", userId)
            put("rating", 4)
            put("comment", "Интересный маршрут по центру Мурома, хотелось бы побольше времени у набережной.")
            put("status", Review.STATUS_PENDING)
            put("created_at", "2026-12-01 12:15")
        })

        // Раздел «О нас»
        db.insert("about_info", null, ContentValues().apply {
            put("id", 1L)
            put("title", "О проекте «Былинный.Муром»")
            put(
                "description",
                "«Былинный.Муром» — городская витрина мероприятий Мурома, объединяющая расписание событий, удобный подбор по дате, времени, типу, месту проведения и возрастному ограничению, а также регистрацию участников и управление афишей."
            )
            put("contact_name", "Свистунова Екатерина Михайловна")
            put("contact_email", "svistuniva05@mail.ru")
            put("updated_at", "2026-12-01 12:00")
        })
    }

    private fun insertSeedUser(
        db: SQLiteDatabase,
        firstName: String,
        lastName: String,
        email: String,
        passwordPlain: String,
        role: String
    ): Long {
        return db.insert("users", null, ContentValues().apply {
            put("first_name", firstName)
            put("last_name", lastName)
            put("email", email.lowercase().trim())
            put("password_hash", sha256(passwordPlain))
            put("role", role)
            put("created_at", "2026-12-01 10:00")
        })
    }

    private fun insertSeedEvent(
        db: SQLiteDatabase,
        title: String,
        typeId: Long,
        shortDescription: String,
        fullDescription: String,
        location: String,
        eventDate: String,
        startTime: String,
        ageRating: String,
        price: Int,
        capacity: Int,
        imageKey: String
    ): Long {
        return db.insert("events", null, ContentValues().apply {
            put("title", title)
            put("type_id", typeId)
            put("short_description", shortDescription)
            put("full_description", fullDescription)
            put("location", location)
            put("event_date", eventDate)
            put("start_time", startTime)
            put("age_rating", ageRating)
            put("price", price)
            put("capacity", capacity)
            put("image_key", imageKey)
        })
    }

    companion object {
        const val DATABASE_NAME = "bylynny_murom.db"
        const val DATABASE_VERSION = 2

        /**
         * Вычисляет SHA-256 хэш пароля.
         */
        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}