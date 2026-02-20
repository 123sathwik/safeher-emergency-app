package com.safeher.emergency.services;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import androidx.core.content.ContextCompat;

import com.safeher.emergency.utils.SilentSmsHandler;

public class SilentSosService extends AccessibilityService {

    private static final String TAG = "SilentSosService";
    private int volumeUpCount = 0;
    private long lastPressTime = 0;
    private static final long RESET_INTERVAL_MS = 5000;
    private static final int TRIGGER_COUNT = 3;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used
    }

    @Override
    public void onInterrupt() {
        // Not used
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        int action = event.getAction();

        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && action == KeyEvent.ACTION_DOWN) {
            long currentTime = System.currentTimeMillis();
            
            if (currentTime - lastPressTime > RESET_INTERVAL_MS) {
                volumeUpCount = 1;
            } else {
                volumeUpCount++;
            }
            
            lastPressTime = currentTime;
            Log.d(TAG, "Volume UP pressed: " + volumeUpCount);

            if (volumeUpCount >= TRIGGER_COUNT) {
                Log.d(TAG, "Rapid Volume UP detected! Triggering Silent SOS.");
                volumeUpCount = 0; // Reset
                triggerEmergency();
            }
        }
        
        return super.onKeyEvent(event);
    }

    private void triggerEmergency() {
        // Start Location Tracking
        Intent serviceIntent = new Intent(this, BackgroundLocationService.class);
        ContextCompat.startForegroundService(this, serviceIntent);
        
        // Send Silent SMS
        SilentSmsHandler.triggerSilentSOS(this);
    }
}
