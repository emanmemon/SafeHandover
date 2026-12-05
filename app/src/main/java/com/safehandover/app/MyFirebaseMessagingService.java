package com.safehandover.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;

public class MyFirebaseMessagingService extends FirebaseMessagingService {
    private static final String CHANNEL = "safehandover_alerts";

    @Override
    public void onNewToken(@NonNull String token) {
        String uid = Fb.uid();
        if (uid != null) Fb.db().collection(C.USERS).document(uid).update("fcmToken", token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage m) {
        RemoteMessage.Notification n = m.getNotification();
        if (n == null) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "SafeHandover Alerts",
                    NotificationManager.IMPORTANCE_HIGH));
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, SplashActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder nb = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(n.getTitle())
                .setContentText(n.getBody())
                .setAutoCancel(true)
                .setContentIntent(pi);
        nm.notify((int) System.currentTimeMillis(), nb.build());
    }
}
