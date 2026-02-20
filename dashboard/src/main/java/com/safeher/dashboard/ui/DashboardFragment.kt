package com.safeher.dashboard.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.safeher.dashboard.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvWelcome.text = "Welcome to SafeHer Dashboard"
        
        requestPermissionsAndOptimization()

        binding.btnLaunchSos.setOnClickListener {
            val intent = android.content.Intent(requireContext(), com.safeher.emergency.ui.EmergencyActivity::class.java)
            startActivity(intent)
        }

        setupAiToggles()
    }

    private fun setupAiToggles() {
        binding.switchVoice.setOnCheckedChangeListener { _, isChecked ->
            val intent = android.content.Intent(requireContext(), com.safeher.emergency.services.VoiceEmergencyService::class.java)
            if (isChecked) {
                requireContext().startForegroundService(intent)
            } else {
                requireContext().stopService(intent)
            }
        }

        binding.switchFall.setOnCheckedChangeListener { _, isChecked ->
            val intent = android.content.Intent(requireContext(), com.safeher.emergency.services.FallDetectionService::class.java)
            if (isChecked) {
                requireContext().startForegroundService(intent)
            } else {
                requireContext().stopService(intent)
            }
        }
    }

    private fun requestPermissionsAndOptimization() {
        val permissions = mutableListOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            permissions.add(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        permissions.add(android.Manifest.permission.CALL_PHONE)
        permissions.add(android.Manifest.permission.RECORD_AUDIO)
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            permissions.add(android.Manifest.permission.ACTIVITY_RECOGNITION)
        }

        androidx.core.app.ActivityCompat.requestPermissions(
            requireActivity(),
            permissions.toTypedArray(),
            200
        )

        // Battery Optimization
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val intent = android.content.Intent()
            val packageName = requireContext().packageName
            val pm = requireContext().getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                intent.action = android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                intent.data = android.net.Uri.parse("package:$packageName")
                startActivity(intent)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
