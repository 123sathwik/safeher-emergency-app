package com.safeher.emergency.utils;

import android.content.Context;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class SilentSmsHandler {
    private static final String TAG = "SilentSmsHandler";

    public static void triggerSilentSOS(Context context) {
        String userId = FirebaseAuth.getInstance().getCurrentUser() != null ? 
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;

        if (userId == null) {
            Log.e(TAG, "No user logged in, cannot send SOS");
            return;
        }

        FirebaseFirestore.getInstance().collection("users").document(userId).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String g1 = document.getString("guardian1");
                        String g2 = document.getString("guardian2");
                        String name = document.getString("name");
                        if (name == null) name = "User";

                        List<String> numbers = new ArrayList<>();
                        if (g1 != null && !g1.isEmpty()) numbers.add(g1);
                        if (g2 != null && !g2.isEmpty()) numbers.add(g2);

                        if (numbers.isEmpty()) {
                            Log.w(TAG, "No guardian numbers found");
                            return;
                        }

                        String message = "🚨 EMERGENCY! " + name + " triggered a silent SOS.\n" +
                                "Track live: https://safeher-a1857.web.app/?id=" + userId;

                        sendSms(numbers, message);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Failed to fetch guardians: " + e.getMessage()));
    }

    private static void sendSms(List<String> numbers, String message) {
        try {
            SmsManager smsManager = SmsManager.getDefault();
            for (String number : numbers) {
                smsManager.sendTextMessage(number, null, message, null, null);
                Log.d(TAG, "Silent SMS sent to: " + number);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error sending silent SMS: " + e.getMessage());
        }
    }
}
