package ru.murom.bylynny.ui.about

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import ru.murom.bylynny.MainActivity
import ru.murom.bylynny.databinding.FragmentAboutBinding
import ru.murom.bylynny.model.AboutInfo
import ru.murom.bylynny.model.User

/**
 * Экран «О нас»: отображает сведения о платформе и контакты,
 * а для администратора предоставляет форму редактирования.
 */
class AboutFragment : Fragment() {

    private var _binding: FragmentAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity
        val currentUser = mainActivity.sessionManager.getCurrentUser()
        val isAdmin = currentUser?.role == User.ROLE_ADMIN

        bindInfo(mainActivity.repository.getAboutInfo(), isAdmin)

        if (isAdmin) {
            binding.btnSaveAbout.setOnClickListener {
                val title = binding.etAboutTitle.text?.toString().orEmpty().trim()
                val description = binding.etAboutDescription.text?.toString().orEmpty().trim()
                val contactName = binding.etAboutContactName.text?.toString().orEmpty().trim()
                val contactEmail = binding.etAboutContactEmail.text?.toString().orEmpty().trim()

                if (title.isBlank() || description.isBlank() || contactName.isBlank() || contactEmail.isBlank()) {
                    Toast.makeText(requireContext(), "Заполните все поля раздела", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val updated = AboutInfo(
                    id = 1L,
                    title = title,
                    description = description,
                    contactName = contactName,
                    contactEmail = contactEmail
                )
                mainActivity.repository.updateAboutInfo(updated)
                bindInfo(mainActivity.repository.getAboutInfo(), isAdmin = true)
                Toast.makeText(requireContext(), "Информация «О нас» обновлена", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bindInfo(info: AboutInfo, isAdmin: Boolean) {
        binding.tvAboutTitle.text = info.title
        binding.tvAboutDescription.text = info.description
        binding.tvAboutContacts.text = "Контакты: ${info.contactName} • ${info.contactEmail}"
        binding.tvAboutUpdatedAt.text = if (info.updatedAt.isBlank()) "" else "Обновлено: ${info.updatedAt}"

        binding.cardAdminEditAbout.visibility = if (isAdmin) View.VISIBLE else View.GONE
        if (isAdmin) {
            binding.etAboutTitle.setText(info.title)
            binding.etAboutDescription.setText(info.description)
            binding.etAboutContactName.setText(info.contactName)
            binding.etAboutContactEmail.setText(info.contactEmail)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}