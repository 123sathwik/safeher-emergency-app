package com.safeher.emergency.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.safeher.emergency.services.EmergencyTrackingService;
import com.safeher.emergency.utils.SilentSmsHandler;

public class PowerButtonReceiver extends BroadcastReceiver {
    private static final String TAG = "PowerButtonReceiver";
    private static int clickCount = 0;
    private static long lastClickTime = 0;
    private static final long COOLDOWN_MS = 30000;
    private static final long RESET_MS = 3000; // Reset count if no activity for 3 seconds

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_SCREEN_ON.equals(intent.getAction()) || 
            Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
            
            long currentTime = System.currentTimeMillis();
            
            if (currentTime - lastClickTime > RESET_MS) {
                clickCount = 1;
            } else {
                clickCount++;
            }
            
            lastClickTime = currentTime;
            Log.d(TAG, "Screen Toggle detected: " + clickCount);

            if (clickCount >= 5) { // Rapid toggles indicate emergency
                triggerEmergency(context);
                clickCount = 0;
            }
        }
    }

    private void triggerEmergency(Context context) {
        Log.d(TAG, "Rapid Power toggles detected! Triggering SOS.");
        
        // Start Service
        Intent serviceIntent = new Intent(context, EmergencyTrackingService.class);
        ContextCompat.startForegroundService(context, serviceIntent);
        
        // Send SMS
        SilentSmsHandler.triggerSilentSOS(context);
    }
}
