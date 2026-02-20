package com.safeher.emergency.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.safeher.emergency.R
import com.safeher.emergency.databinding.ActivityEmergencyBinding

class EmergencyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmergencyBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var isTracking = false
    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private var userName: String = "User"
    private var locationCallback: LocationCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmergencyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val pulse = AnimationUtils.loadAnimation(this, R.anim.pulse)
        binding.vPulse.startAnimation(pulse)

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnSos.setOnClickListener {
            if (hasLocationPermission()) {
                sendEmergencyAlert()
            } else {
                Toast.makeText(this, "Location permission required. Restart app once.", Toast.LENGTH_LONG).show()
            }
        }

        binding.btnStopSos.setOnClickListener {
            stopSosTracking()
        }

        // Emergency Services Dialer
        binding.btnPolice.setOnClickListener { dialNumber("100") }
        binding.btnAmbulance.setOnClickListener { dialNumber("108") }
        binding.btnFire.setOnClickListener { dialNumber("101") }
        binding.btnWomen.setOnClickListener { dialNumber("1091") }
        binding.btnNational.setOnClickListener { dialNumber("112") }
    }

    private fun dialNumber(number: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$number")
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open dialer", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun sendEmergencyAlert() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSos.isEnabled = false

        if (!hasLocationPermission()) {
             binding.progressBar.visibility = View.GONE
             binding.btnSos.isEnabled = true
             Toast.makeText(this, "Location permission required.", Toast.LENGTH_LONG).show()
             return
        }

        // Get initial location for preview
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                lastLat = location.latitude
                lastLon = location.longitude
                fetchGuardiansAndPreview(location.latitude, location.longitude)
            } else {
                startOneTimeLocationFetch()
            }
        }.addOnFailureListener {
            binding.progressBar.visibility = View.GONE
            binding.btnSos.isEnabled = true
            Log.e("SOS", "Location Error: ${it.message}")
            Toast.makeText(this, "Location error: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startOneTimeLocationFetch() {
        val request = Priority.PRIORITY_HIGH_ACCURACY
        
        try {
            fusedLocationClient.getCurrentLocation(request, null).addOnSuccessListener { location ->
                if (location != null) {
                    lastLat = location.latitude
                    lastLon = location.longitude
                    fetchGuardiansAndPreview(location.latitude, location.longitude)
                } else {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSos.isEnabled = true
                    Toast.makeText(this, "Could not get location. Ensure GPS is ON.", Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: SecurityException) {
            binding.progressBar.visibility = View.GONE
            binding.btnSos.isEnabled = true
        }
    }

    private fun fetchGuardiansAndPreview(lat: Double, lon: Double) {
        val userId = auth.currentUser?.uid ?: return
        
        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                binding.progressBar.visibility = View.GONE
                binding.btnSos.isEnabled = true
                if (document != null && document.exists()) {
                    val g1 = document.getString("guardian1")
                    val g2 = document.getString("guardian2")
                    userName = document.getString("name") ?: "User"
                    
                    val message = "🚨 HELP! I am in danger\n" +
                                  "Track my live location:\n" +
                                  "https://safeher-a1857.web.app/?id=$userId"
                    
                    showSosPreview(g1, g2, message)
                } else {
                    Toast.makeText(this, "User profile not found in Firestore", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                binding.btnSos.isEnabled = true
                Log.e("SOS", "Firestore Error: ${it.message}")
                Toast.makeText(this, "Error fetching guardians: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showSosPreview(g1: String?, g2: String?, message: String) {
        val guardianNumbers = listOfNotNull(g1, g2)
        val contacts = guardianNumbers.joinToString(", ")
        
        AlertDialog.Builder(this)
            .setTitle("SOS Message Preview")
            .setMessage("Message:\n$message\n\nTo Guardians:\n$contacts")
            .setPositiveButton("SEND") { _, _ ->
                startLiveTracking()
                sendSOSMessage(message, guardianNumbers)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun startLiveTracking() {
        if (isTracking) return
        
        isTracking = true
        binding.btnSos.visibility = View.GONE
        binding.sosButtonContainer.visibility = View.GONE
        binding.btnStopSos.visibility = View.VISIBLE
        binding.tvEmergencySubtitle.text = "LIVE TRACKING ACTIVE"

        val serviceIntent = Intent(this, com.safeher.emergency.services.EmergencyTrackingService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        
        Toast.makeText(this, "Emergency Tracking Started", Toast.LENGTH_SHORT).show()
    }

    private fun stopSosTracking() {
        val serviceIntent = Intent(this, com.safeher.emergency.services.EmergencyTrackingService::class.java).apply {
            action = com.safeher.emergency.services.EmergencyTrackingService.ACTION_STOP
        }
        startService(serviceIntent)
        
        isTracking = false
        
        binding.btnStopSos.visibility = View.GONE
        binding.btnSos.visibility = View.VISIBLE
        binding.sosButtonContainer.visibility = View.VISIBLE
        binding.tvEmergencySubtitle.text = "Press the button to alert guardians"

        Toast.makeText(this, "Emergency Tracking Stopped", Toast.LENGTH_SHORT).show()
    }

    private fun sendSOSMessage(message: String, guardians: List<String>) {
        val numbers = guardians.filter { it.isNotBlank() }.joinToString(";")
        if (numbers.isEmpty()) {
            Toast.makeText(this, "No guardian numbers found", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$numbers")
                putExtra("sms_body", message)
            }
            startActivity(smsIntent)
            
            Toast.makeText(this, "SOS message opened in SMS app", Toast.LENGTH_SHORT).show()

            val primaryGuardian = guardians.firstOrNull { it.isNotBlank() }
            if (primaryGuardian != null) {
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        Toast.makeText(this, "Calling Guardian...", Toast.LENGTH_SHORT).show()
                        val callIntent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$primaryGuardian")
                        }
                        startActivity(callIntent)
                    } catch (e: Exception) {
                        Log.e("SOS_CALL", "Error launching dialer: ${e.message}")
                    }
                }, 2000)
            }

        } catch (e: Exception) {
            Log.e("SOS_INTENT", "Error launching SOS intents: ${e.message}")
            Toast.makeText(this, "Could not open emergency apps", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
    }
}
