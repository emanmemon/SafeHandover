package com.safehandover.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Ui;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Guardian shares location ONLY if the parent consented for this request. Auto-stops after 60 minutes. */
public class JourneyActivity extends AppCompatActivity {
    private static final long LIMIT_MS = 60 * 60 * 1000L;

    private String requestId, parentId;
    private boolean consent = false, sharing = false;
    private long expiresAt;
    private FusedLocationProviderClient fused;
    private LocationCallback callback;
    private CountDownTimer timer;
    private TextView tvStatus, tvTimer;
    private Button btnToggle;

    private final ActivityResultLauncher<String> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startSharing();
                else Toast.makeText(this, "Location permission denied.", Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_journey);
        Ui.header(this, "Safety Journey");
        tvStatus = findViewById(R.id.tvStatus);
        tvTimer = findViewById(R.id.tvTimer);
        btnToggle = findViewById(R.id.btnToggle);
        fused = LocationServices.getFusedLocationProviderClient(this);
        requestId = getIntent().getStringExtra("requestId");

        btnToggle.setEnabled(false);
        Fb.db().collection(C.REQUESTS).document(requestId).get().addOnSuccessListener(d -> {
            parentId = d.getString("parentId");
            consent = Boolean.TRUE.equals(d.getBoolean("locationConsent"));
            if (consent && C.COMPLETED.equals(d.getString("status"))) {
                tvStatus.setText("Parent consent: GRANTED\nLocation sharing: OFF\nSharing is limited to 60 minutes.");
                btnToggle.setEnabled(true);
            } else {
                tvStatus.setText("Location sharing is not available: the parent did not consent for this journey.");
            }
        });

        btnToggle.setOnClickListener(v -> {
            if (sharing) stopSharing(true);
            else if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) startSharing();
            else permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        });
    }

    @SuppressLint("MissingPermission")
    private void startSharing() {
        if (!consent) return;
        expiresAt = System.currentTimeMillis() + LIMIT_MS;
        callback = new LocationCallback() {
            @Override public void onLocationResult(@NonNull LocationResult r) {
                Location l = r.getLastLocation();
                if (l == null) return;
                Map<String, Object> m = new HashMap<>();
                m.put("lat", l.getLatitude());
                m.put("lng", l.getLongitude());
                m.put("active", true);
                m.put("parentId", parentId);
                m.put("guardianId", Fb.uid());
                m.put("expiresAt", expiresAt);
                m.put("updatedAt", FieldValue.serverTimestamp());
                Fb.db().collection(C.JOURNEYS).document(requestId).set(m, SetOptions.merge());
            }
        };
        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000).build();
        fused.requestLocationUpdates(req, callback, Looper.getMainLooper());
        sharing = true;
        btnToggle.setText("Stop sharing");
        tvStatus.setText("Parent consent: GRANTED\nLocation sharing: ON (visible to parent)");
        timer = new CountDownTimer(LIMIT_MS, 1000) {
            @Override public void onTick(long ms) {
                long s = ms / 1000;
                tvTimer.setText(String.format(Locale.US, "Auto-stops in %02d:%02d", s / 60, s % 60));
            }
            @Override public void onFinish() { stopSharing(true); }
        }.start();
        Fb.notifyUser(parentId, "Journey started", "Location sharing is now ON for the approved journey.");
        Fb.audit("JOURNEY_START", "Request " + requestId);
    }

    private void stopSharing(boolean notify) {
        if (!sharing) return;
        sharing = false;
        if (callback != null) fused.removeLocationUpdates(callback);
        if (timer != null) timer.cancel();
        Map<String, Object> m = new HashMap<>();
        m.put("active", false);
        m.put("parentId", parentId);
        m.put("guardianId", Fb.uid());
        m.put("updatedAt", FieldValue.serverTimestamp());
        Fb.db().collection(C.JOURNEYS).document(requestId).set(m, SetOptions.merge());
        if (notify) {
            Fb.notifyUser(parentId, "Journey ended", "Location sharing has been turned OFF.");
            Fb.audit("JOURNEY_END", "Request " + requestId);
        }
        btnToggle.setText("Start sharing");
        tvTimer.setText("");
        tvStatus.setText("Parent consent: GRANTED\nLocation sharing: OFF");
    }

    @Override
    protected void onDestroy() {
        stopSharing(true);
        super.onDestroy();
    }
}
