package com.safeher.emergency.ui

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import androidx.appcompat.app.AppCompatActivity
import com.safeher.emergency.databinding.ActivitySosConfirmationBinding
import com.safeher.emergency.services.EmergencyTrackingService

class SosConfirmationActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySosConfirmationBinding
    private var timer: CountDownTimer? = null
    private var isTriggered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySosConfirmationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val triggerType = intent.getStringExtra("trigger_type") ?: "DETECTION"
        binding.tvTriggerType.text = "$triggerType DETECTED"

        startCountdown()

        binding.btnCancel.setOnClickListener {
            timer?.cancel()
            finish()
        }
    }

    private fun startCountdown() {
        timer = object : CountDownTimer(10000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000) + 1
                binding.tvCountdown.text = seconds.toString()
            }

            override fun onFinish() {
                if (!isFinishing && !isTriggered) {
                    isTriggered = true
                    triggerEmergency()
                }
            }
        }.start()
    }

    private fun triggerEmergency() {
        // Start the actual emergency activity
        val intent = Intent(this, EmergencyActivity::class.java).apply {
            putExtra("auto_start", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }
}
