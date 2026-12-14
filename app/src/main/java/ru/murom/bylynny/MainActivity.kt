package ru.murom.bylynny

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import ru.murom.bylynny.data.db.DatabaseHelper
import ru.murom.bylynny.data.repository.EventRepository
import ru.murom.bylynny.databinding.ActivityMainBinding
import ru.murom.bylynny.model.User
import ru.murom.bylynny.session.SessionManager
import ru.murom.bylynny.ui.about.AboutFragment
import ru.murom.bylynny.ui.admin.AdminEventsFragment
import ru.murom.bylynny.ui.admin.AdminStatsFragment
import ru.murom.bylynny.ui.auth.AuthFragment
import ru.murom.bylynny.ui.home.HomeFragment
import ru.murom.bylynny.ui.user.FavoritesFragment
import ru.murom.bylynny.ui.user.MyEventsFragment

/**
 * Главная активность приложения «Былинный.Муром».
 * Управляет навигацией между вкладками по ролям (Гость, Пользователь, Администратор)
 * и сменой аккаунта.
 */
class MainActivity : AppCompatActivity() {

    lateinit var binding: ActivityMainBinding
        private set

    lateinit var dbHelper: DatabaseHelper
        private set

    lateinit var repository: EventRepository
        private set

    lateinit var sessionManager: SessionManager
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applySystemBarInsets()

        dbHelper = DatabaseHelper(this)
        repository = EventRepository(dbHelper)
        sessionManager = SessionManager(this)

        binding.btnLogout.setOnClickListener {
            logoutAndSwitchAccount()
        }

        setupNavigationForCurrentRole(openDefaultTab = savedInstanceState == null)
    }

    private fun applySystemBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.topAppBar.updatePadding(top = systemBars.top)
            binding.bottomNavigation.updatePadding(bottom = systemBars.bottom)
            insets
        }
    }

    /**
     * Обновляет верхнюю панель статуса, нижнее меню и активный экран
     * в зависимости от текущей роли в SessionManager.
     */
    fun setupNavigationForCurrentRole(openDefaultTab: Boolean = true) {
        val currentUser = sessionManager.getCurrentUser()

        when (currentUser?.role) {
            User.ROLE_ADMIN -> {
                binding.tvRoleStatus.text =
                    "Администратор: ${currentUser.firstName} ${currentUser.lastName}"
                binding.btnLogout.visibility = View.VISIBLE
                binding.btnLogout.text = "Выйти"

                binding.bottomNavigation.menu.clear()
                binding.bottomNavigation.inflateMenu(R.menu.menu_admin)
            }

            User.ROLE_USER -> {
                binding.tvRoleStatus.text =
                    "Пользователь: ${currentUser.firstName} ${currentUser.lastName}"
                binding.btnLogout.visibility = View.VISIBLE
                binding.btnLogout.text = "Выйти"

                binding.bottomNavigation.menu.clear()
                binding.bottomNavigation.inflateMenu(R.menu.menu_user)
            }

            else -> {
                binding.tvRoleStatus.text = "Режим: Гость"
                binding.btnLogout.visibility = View.GONE

                binding.bottomNavigation.menu.clear()
                binding.bottomNavigation.inflateMenu(R.menu.menu_guest)
            }
        }

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            handleMenuSelection(item.itemId)
            true
        }

        if (openDefaultTab) {
            binding.bottomNavigation.selectedItemId = R.id.nav_home
            handleMenuSelection(R.id.nav_home)
        }
    }

    /**
     * Сбрасывает текущий аккаунт и переводит приложение в режим гостя
     * с открытием экрана входа / смены аккаунта.
     */
    fun logoutAndSwitchAccount() {
        sessionManager.logout()
        setupNavigationForCurrentRole(openDefaultTab = false)
        binding.bottomNavigation.selectedItemId = R.id.nav_auth
        handleMenuSelection(R.id.nav_auth)
    }

    private fun handleMenuSelection(itemId: Int) {
        when (itemId) {
            R.id.nav_home -> {
                binding.topAppBar.title = "Главное — Былинный.Муром"
                openFragment(HomeFragment())
            }

            R.id.nav_favorites -> {
                binding.topAppBar.title = "Избранное"
                openFragment(FavoritesFragment())
            }

            R.id.nav_my_events -> {
                binding.topAppBar.title = "Мои мероприятия"
                openFragment(MyEventsFragment())
            }

            R.id.nav_admin_manage -> {
                binding.topAppBar.title = "Мероприятия и Отзывы"
                openFragment(AdminEventsFragment())
            }

            R.id.nav_admin_stats -> {
                binding.topAppBar.title = "Статистика"
                openFragment(AdminStatsFragment())
            }

            R.id.nav_about -> {
                binding.topAppBar.title = "О нас"
                openFragment(AboutFragment())
            }

            R.id.nav_auth -> {
                binding.topAppBar.title = "Вход и регистрация"
                openFragment(AuthFragment())
            }
        }
    }

    fun openFragment(fragment: Fragment, addToBackStack: Boolean = false) {
        val tx = supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
        if (addToBackStack) {
            tx.addToBackStack(null)
        }
        tx.commit()
    }
}