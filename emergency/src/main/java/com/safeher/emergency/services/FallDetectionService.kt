package com.safeher.emergency.services

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.safeher.emergency.ui.SosConfirmationActivity
import kotlin.math.sqrt

class FallDetectionService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private val TAG = "FallDetection"

    // Detection Thresholds
    private val FALL_THRESHOLD = 0.5f // m/s^2 (Free fall)
    private val IMPACT_THRESHOLD = 25.0f // m/s^2 (Hard impact)
    private val INACTIVITY_MOVE_THRESHOLD = 2.0f // m/s^2

    private var impactDetected = false
    private var lastImpactTime = 0L
    private val INACTIVITY_DELAY = 15000L // 15 seconds

    private val handler = Handler(Looper.getMainLooper())
    private var inactivityCheckRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(2002, createNotification())
        
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun createNotification(): Notification {
        val channelId = "fall_detection"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "SafeHer Fall Detection", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("SafeHer Motion Guard")
            .setContentText("Monitoring for falls and impacts...")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val acceleration = sqrt(x * x + y * y + z * z)

            // Step 1: Detect free fall or sudden movement
            if (acceleration < FALL_THRESHOLD) {
                Log.d(TAG, "Detection State: Potential Freefall")
            }

            // Step 2: Detect Impact
            if (acceleration > IMPACT_THRESHOLD) {
                Log.d(TAG, "Impact Detected: ${acceleration}m/s^2")
                impactDetected = true
                lastImpactTime = System.currentTimeMillis()
                startInactivityCheck()
            }
            
            // Step 3: Check for movement during inactivity check
            if (impactDetected && acceleration > INACTIVITY_MOVE_THRESHOLD) {
                if (System.currentTimeMillis() - lastImpactTime > 2000) { // Slight buffer after impact
                    Log.d(TAG, "Movement detected after impact. Potential safe state.")
                    cancelInactivityCheck()
                }
            }
        }
    }

    private fun startInactivityCheck() {
        cancelInactivityCheck()
        inactivityCheckRunnable = Runnable {
            Log.d(TAG, "No significant movement after impact. Triggering SOS.")
            triggerConfirmation("FALL / UNCONSCIOUS")
        }
        handler.postDelayed(inactivityCheckRunnable!!, INACTIVITY_DELAY)
    }

    private fun cancelInactivityCheck() {
        inactivityCheckRunnable?.let { handler.removeCallbacks(it) }
        impactDetected = false
    }

    private fun triggerConfirmation(type: String) {
        val intent = Intent(this, SosConfirmationActivity::class.java).apply {
            putExtra("trigger_type", type)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
