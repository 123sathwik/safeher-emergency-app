package com.safeher.authentication.ui.registration

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.safeher.authentication.databinding.FragmentRegistrationBinding
import com.safeher.authentication.R

class RegistrationFragment : Fragment() {

    private var _binding: FragmentRegistrationBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistrationViewModel by viewModels()

    private val phoneAuthLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val name = binding.etName.text.toString()
            val phone = binding.etPhone.text.toString()
            val g1 = binding.etGuardian1.text.toString()
            val g2 = binding.etGuardian2.text.toString()
            viewModel.register(name, phone, g1, g2)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegistrationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnRegister.setOnClickListener {
            val name = binding.etName.text.toString()
            val phone = binding.etPhone.text.toString()
            val g1 = binding.etGuardian1.text.toString()
            val g2 = binding.etGuardian2.text.toString()
            
            if (name.isBlank() || phone.length != 10 || g1.length != 10 || g2.length != 10) {
                Toast.makeText(requireContext(), "Please fill all fields correctly", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val intent = android.content.Intent(requireContext(), com.safeher.authentication.ui.phoneauth.PhoneAuthActivity::class.java).apply {
                putExtra("phone_number", phone)
            }
            phoneAuthLauncher.launch(intent)
        }

        viewModel.registrationState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is RegistrationViewModel.RegistrationState.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnRegister.isEnabled = false
                }
                is RegistrationViewModel.RegistrationState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), "Registration Successful", Toast.LENGTH_SHORT).show()
                    // Navigate to Dashboard using deep link to decouple modules
                    findNavController().navigate(android.net.Uri.parse("safeher://dashboard"))
                }
                is RegistrationViewModel.RegistrationState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
                else -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnRegister.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
