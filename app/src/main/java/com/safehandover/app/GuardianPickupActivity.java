package com.safehandover.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Ui;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Guardian sees the pickup status and generates a time-limited QR + OTP. */
public class GuardianPickupActivity extends AppCompatActivity {
    private static final long CODE_LIFETIME_MS = 10 * 60 * 1000L;

    private String requestId;
    private TextView tvInfo, tvOtp, tvTimer;
    private ImageView ivQr;
    private Button btnGenerate, btnJourney;
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_guardian_pickup);
        Ui.header(this, "Pickup Details");
        tvInfo = findViewById(R.id.tvInfo);
        tvOtp = findViewById(R.id.tvOtp);
        tvTimer = findViewById(R.id.tvTimer);
        ivQr = findViewById(R.id.ivQr);
        btnGenerate = findViewById(R.id.btnGenerate);
        btnJourney = findViewById(R.id.btnJourney);
        requestId = getIntent().getStringExtra("requestId");

        btnGenerate.setOnClickListener(v -> generate());
        btnJourney.setOnClickListener(v -> {
            Intent i = new Intent(this, JourneyActivity.class);
            i.putExtra("requestId", requestId);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Fb.db().collection(C.REQUESTS).document(requestId).get().addOnSuccessListener(d -> {
            String st = Fb.s(d, "status");
            tvInfo.setText("Child: " + Fb.s(d, "childName") + "\nPickup time: " + Fb.s(d, "pickupDisplay")
                    + "\nType: " + Fb.s(d, "type") + "\nStatus: " + st
                    + (C.PENDING.equals(st) ? "\n(Waiting for school staff approval)" : "")
                    + (C.COMPLETED.equals(st) ? "\nHandover done: " + Fb.fmt(Fb.ts(d, "handoverTime")) : ""));
            btnGenerate.setVisibility(C.APPROVED.equals(st) ? View.VISIBLE : View.GONE);
            btnJourney.setVisibility(C.COMPLETED.equals(st) && Boolean.TRUE.equals(d.getBoolean("locationConsent"))
                    ? View.VISIBLE : View.GONE);
            showExisting(d);
        });
    }

    private void showExisting(DocumentSnapshot d) {
        String otp = d.getString("otp");
        Long exp = d.getLong("otpExpiry");
        if (C.APPROVED.equals(Fb.s(d, "status")) && otp != null && exp != null
                && exp > System.currentTimeMillis() && !Boolean.TRUE.equals(d.getBoolean("otpUsed"))) {
            showCode(otp, exp);
        } else {
            ivQr.setVisibility(View.GONE);
            tvOtp.setText("");
            tvTimer.setText("");
        }
    }

    private void generate() {
        String otp = String.format(Locale.US, "%06d", new SecureRandom().nextInt(1000000));
        long exp = System.currentTimeMillis() + CODE_LIFETIME_MS;
        Map<String, Object> m = new HashMap<>();
        m.put("otp", otp);
        m.put("otpExpiry", exp);
        m.put("otpUsed", false);
        Fb.db().collection(C.REQUESTS).document(requestId).update(m).addOnSuccessListener(x -> {
            Fb.audit("CODE_GENERATED", "Request " + requestId);
            showCode(otp, exp);
        }).addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void showCode(String otp, long expiry) {
        try {
            Bitmap bmp = new BarcodeEncoder().encodeBitmap("SH|" + requestId + "|" + otp,
                    BarcodeFormat.QR_CODE, 700, 700);
            ivQr.setImageBitmap(bmp);
            ivQr.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            Toast.makeText(this, "QR error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        tvOtp.setText("OTP: " + otp);
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(Math.max(1, expiry - System.currentTimeMillis()), 1000) {
            @Override public void onTick(long ms) {
                long s = ms / 1000;
                tvTimer.setText(String.format(Locale.US, "Expires in %02d:%02d (single use)", s / 60, s % 60));
            }
            @Override public void onFinish() {
                tvTimer.setText("Code expired. Generate a new one.");
                ivQr.setVisibility(View.GONE);
                tvOtp.setText("");
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        super.onDestroy();
    }
}
