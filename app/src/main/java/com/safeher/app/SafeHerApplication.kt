package com.safeher.app

import android.app.Application
import com.google.firebase.FirebaseApp

class SafeHerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.google.firebase.FirebaseApp.initializeApp(this)
        
        setupShakeDetection()
    }

    private fun setupShakeDetection() {
        val sensorManager = getSystemService(android.content.Context.SENSOR_SERVICE) as android.hardware.SensorManager
        val accelerometer = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
        val shakeDetector = com.safeher.emergency.utils.ShakeDetector()
        
        shakeDetector.setOnShakeListener {
            android.util.Log.d("SafeHerApp", "Shake detected! Triggering SOS.")
            
            // Trigger Service
            val serviceIntent = android.content.Intent(this, com.safeher.emergency.services.BackgroundLocationService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(this, serviceIntent)
            
            // Trigger SMS
            com.safeher.emergency.utils.SilentSmsHandler.triggerSilentSOS(this)
        }
        
        sensorManager.registerListener(shakeDetector, accelerometer, android.hardware.SensorManager.SENSOR_DELAY_UI)
    }
}
