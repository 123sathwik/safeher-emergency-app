package com.safeher.emergency.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.safeher.emergency.services.BackgroundLocationService;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Phone rebooted, checking SOS status...");
            checkAndRestartService(context);
        }
    }

    private void checkAndRestartService(Context context) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getCurrentUser() != null ? 
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;

        if (userId == null) return;

        db.collection("liveLocations").document(userId).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        Boolean isActive = document.getBoolean("isActive");
                        Boolean isEmergency = document.getBoolean("isEmergency");
                        
                        if (Boolean.TRUE.equals(isActive) || Boolean.TRUE.equals(isEmergency)) {
                            Log.d(TAG, "Emergency was active, restarting background tracking...");
                            Intent serviceIntent = new Intent(context, com.safeher.emergency.services.EmergencyTrackingService.class);
                            ContextCompat.startForegroundService(context, serviceIntent);
                        }
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error checking SOS status on boot", e));
    }
}
