package ru.murom.bylynny.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.databinding.FragmentAuthBinding
import ru.murom.bylynny.util.ValidationUtils

/**
 * Экран входа в аккаунт и регистрации нового пользователя.
 * После успешного входа обновляет сессию и нижнее меню по роли.
 */
class AuthFragment : Fragment() {

    private var _binding: FragmentAuthBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAuthBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity

        binding.btnLogin.setOnClickListener {
            val email = binding.etLoginEmail.text?.toString().orEmpty().trim().lowercase()
            val password = binding.etLoginPassword.text?.toString().orEmpty()

            if (!validateLoginForm(email, password)) {
                return@setOnClickListener
            }

            performLogin(mainActivity, email, password)
        }

        binding.btnQuickDemoUser.setOnClickListener {
            performLogin(mainActivity, "user@murom.ru", "user123")
        }

        binding.btnQuickDemoAdmin.setOnClickListener {
            performLogin(mainActivity, "admin@murom.ru", "admin123")
        }

        binding.btnRegister.setOnClickListener {
            val firstName = binding.etRegFirstName.text?.toString().orEmpty().trim()
            val lastName = binding.etRegLastName.text?.toString().orEmpty().trim()
            val email = binding.etRegEmail.text?.toString().orEmpty().trim().lowercase()
            val password = binding.etRegPassword.text?.toString().orEmpty()

            if (!validateRegisterForm(firstName, lastName, email, password)) {
                return@setOnClickListener
            }

            val createdUser = mainActivity.repository.registerUser(
                firstName = firstName,
                lastName = lastName,
                email = email,
                passwordPlain = password
            )

            if (createdUser != null) {
                mainActivity.sessionManager.saveUser(createdUser)
                mainActivity.setupNavigationForCurrentRole(openDefaultTab = true)
                Toast.makeText(
                    requireContext(),
                    "Регистрация прошла успешно! Добро пожаловать, ${createdUser.firstName}",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                binding.etRegEmail.error = "Эта почта уже зарегистрирована"
                Toast.makeText(
                    requireContext(),
                    "Аккаунт с такой почтой уже существует или произошла ошибка",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun validateLoginForm(email: String, password: String): Boolean {
        binding.etLoginEmail.error = null
        binding.etLoginPassword.error = null

        if (email.isEmpty()) {
            binding.etLoginEmail.error = "Введите электронную почту"
            Toast.makeText(requireContext(), "Введите электронную почту", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidEmail(email)) {
            binding.etLoginEmail.error = "Некорректный формат почты"
            Toast.makeText(requireContext(), "Введите корректный адрес электронной почты", Toast.LENGTH_SHORT).show()
            return false
        }

        if (password.isEmpty()) {
            binding.etLoginPassword.error = "Введите пароль"
            Toast.makeText(requireContext(), "Введите пароль", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun validateRegisterForm(
        firstName: String,
        lastName: String,
        email: String,
        password: String
    ): Boolean {
        binding.etRegFirstName.error = null
        binding.etRegLastName.error = null
        binding.etRegEmail.error = null
        binding.etRegPassword.error = null

        if (firstName.isEmpty()) {
            binding.etRegFirstName.error = "Введите имя"
            Toast.makeText(requireContext(), "Введите имя", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidRussianName(firstName)) {
            binding.etRegFirstName.error = "Имя должно содержать только русские буквы"
            Toast.makeText(requireContext(), "Имя должно содержать только русские буквы", Toast.LENGTH_SHORT).show()
            return false
        }

        if (lastName.isEmpty()) {
            binding.etRegLastName.error = "Введите фамилию"
            Toast.makeText(requireContext(), "Введите фамилию", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidRussianName(lastName)) {
            binding.etRegLastName.error = "Фамилия должна содержать только русские буквы"
            Toast.makeText(requireContext(), "Фамилия должна содержать только русские буквы", Toast.LENGTH_SHORT).show()
            return false
        }

        if (email.isEmpty()) {
            binding.etRegEmail.error = "Введите электронную почту"
            Toast.makeText(requireContext(), "Введите электронную почту", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!ValidationUtils.isValidEmail(email)) {
            binding.etRegEmail.error = "Некорректный формат почты"
            Toast.makeText(requireContext(), "Введите корректный адрес электронной почты", Toast.LENGTH_SHORT).show()
            return false
        }

        if (password.isEmpty()) {
            binding.etRegPassword.error = "Введите пароль"
            Toast.makeText(requireContext(), "Введите пароль", Toast.LENGTH_SHORT).show()
            return false
        }

        if (password.length < 6) {
            binding.etRegPassword.error = "Минимум 6 символов"
            Toast.makeText(requireContext(), "Пароль должен содержать не менее 6 символов", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun performLogin(mainActivity: MainActivity, email: String, password: String) {
        val user = mainActivity.repository.login(email, password)
        if (user != null) {
            mainActivity.sessionManager.saveUser(user)
            mainActivity.setupNavigationForCurrentRole(openDefaultTab = true)
            Toast.makeText(
                requireContext(),
                "Вы вошли как ${user.firstName} ${user.lastName}",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(requireContext(), "Неверная почта или пароль", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}