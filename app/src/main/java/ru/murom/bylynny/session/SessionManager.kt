package ru.murom.bylynny.session

import android.content.Context
import ru.murom.bylynny.model.User

/**
 * Хранит данные текущей сессии пользователя (Гость, Пользователь или Администратор).
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("bylinny_murom_session", Context.MODE_PRIVATE)

    fun saveUser(user: User) {
        prefs.edit()
            .putLong(KEY_ID, user.id)
            .putString(KEY_FIRST_NAME, user.firstName)
            .putString(KEY_LAST_NAME, user.lastName)
            .putString(KEY_EMAIL, user.email)
            .putString(KEY_ROLE, user.role)
            .apply()
    }

    fun getCurrentUser(): User? {
        val id = prefs.getLong(KEY_ID, -1L)
        if (id <= 0L) return null
        return User(
            id = id,
            firstName = prefs.getString(KEY_FIRST_NAME, "").orEmpty(),
            lastName = prefs.getString(KEY_LAST_NAME, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            passwordHash = "",
            role = prefs.getString(KEY_ROLE, User.ROLE_USER) ?: User.ROLE_USER
        )
    }

    fun isLoggedIn(): Boolean = getCurrentUser() != null

    fun isAdmin(): Boolean = getCurrentUser()?.role == User.ROLE_ADMIN

    fun logout() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_ID = "user_id"
        private const val KEY_FIRST_NAME = "first_name"
        private const val KEY_LAST_NAME = "last_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_ROLE = "role"
    }
}