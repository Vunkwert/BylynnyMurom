package ru.murom.bylynny.model

/**
 * Модель пользователя приложения.
 *
 * @property id Уникальный идентификатор пользователя.
 * @property firstName Имя пользователя.
 * @property lastName Фамилия пользователя.
 * @property email Электронная почта (используется как логин).
 * @property passwordHash Хэш пароля.
 * @property role Роль пользователя («USER» или «ADMIN»).
 * @property createdAt Дата и время регистрации.
 */
data class User(
    val id: Long = 0,
    val firstName: String,
    val lastName: String,
    val email: String,
    val passwordHash: String,
    val role: String = ROLE_USER,
    val createdAt: String = ""
) {
    companion object {
        const val ROLE_USER = "USER"
        const val ROLE_ADMIN = "ADMIN"
    }
}