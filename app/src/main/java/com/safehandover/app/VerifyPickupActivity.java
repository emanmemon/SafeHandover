package com.safehandover.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Transaction;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Session;
import com.safehandover.app.util.Ui;

import java.util.HashMap;
import java.util.Map;

/**
 * Staff verification: QR/OTP (expiry + single use) + guardian photo check.
 * The final validation runs inside a Firestore transaction so a code can never be used twice.
 */
public class VerifyPickupActivity extends AppCompatActivity {
    private String requestId;
    private DocumentSnapshot req;
    private TextView tvInfo, tvResult;
    private ImageView ivPhoto;
    private EditText etOtp;
    private CheckBox cbPhoto;
    private Button btnConfirm, btnReject;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_verify_pickup);
        Ui.header(this, "Verify Handover");
        tvInfo = findViewById(R.id.tvInfo);
        tvResult = findViewById(R.id.tvResult);
        ivPhoto = findViewById(R.id.ivPhoto);
        etOtp = findViewById(R.id.etOtp);
        cbPhoto = findViewById(R.id.cbPhoto);
        btnConfirm = findViewById(R.id.btnConfirm);
        btnReject = findViewById(R.id.btnReject);

        requestId = getIntent().getStringExtra("requestId");
        String otp = getIntent().getStringExtra("otp");
        if (otp != null) etOtp.setText(otp);

        Fb.db().collection(C.REQUESTS).document(requestId).get().addOnSuccessListener(d -> {
            if (!d.exists()) { toast("Request not found."); finish(); return; }
            req = d;
            tvInfo.setText("Child: " + Fb.s(d, "childName")
                    + "\nGuardian: " + Fb.s(d, "guardianName")
                    + "\nPickup time: " + Fb.s(d, "pickupDisplay")
                    + "\nStatus: " + Fb.s(d, "status"));
            String photo = Fb.s(d, "guardianPhoto");
            if (!photo.isEmpty()) {
                byte[] bytes = Base64.decode(photo, Base64.NO_WRAP);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) ivPhoto.setImageBitmap(bmp);
            }
            if (!C.APPROVED.equals(Fb.s(d, "status"))) {
                tvResult.setText("This request is not in APPROVED state – handover not possible.");
                btnConfirm.setEnabled(false);
            }
        }).addOnFailureListener(e -> toast(e.getMessage()));

        btnConfirm.setOnClickListener(v -> confirm());
        btnReject.setOnClickListener(v -> failVerification("Staff rejected the guardian (identity not confirmed)."));
    }

    private void confirm() {
        if (req == null) return;
        String entered = etOtp.getText().toString().trim();
        if (entered.length() != 6) { toast("Enter the 6-digit OTP (or scan the QR)."); return; }
        if (!cbPhoto.isChecked()) {
            failVerification("Guardian photo did not match / was not confirmed by staff.");
            return;
        }
        btnConfirm.setEnabled(false);
        DocumentReference ref = Fb.db().collection(C.REQUESTS).document(requestId);
        DocumentReference authRef = Fb.db().collection(C.AUTHS).document(Fb.s(req, "authId"));

        Fb.db().runTransaction((Transaction.Function<Void>) tr -> {
            DocumentSnapshot s = tr.get(ref);
            DocumentSnapshot a = tr.get(authRef);
            if (!C.APPROVED.equals(s.getString("status")))
                throw new FirebaseFirestoreException("Request is not approved or already completed.",
                        FirebaseFirestoreException.Code.ABORTED);
            if (Boolean.TRUE.equals(s.getBoolean("otpUsed")))
                throw new FirebaseFirestoreException("This QR/OTP was already used.",
                        FirebaseFirestoreException.Code.ABORTED);
            String otp = s.getString("otp");
            if (otp == null || !otp.equals(entered))
                throw new FirebaseFirestoreException("Invalid OTP / QR code.",
                        FirebaseFirestoreException.Code.ABORTED);
            Long exp = s.getLong("otpExpiry");
            if (exp == null || System.currentTimeMillis() > exp)
                throw new FirebaseFirestoreException("QR/OTP has expired.",
                        FirebaseFirestoreException.Code.ABORTED);
            if (!C.ACTIVE.equals(a.getString("status")))
                throw new FirebaseFirestoreException("Guardian authorization was revoked by the parent.",
                        FirebaseFirestoreException.Code.ABORTED);

            Map<String, Object> upd = new HashMap<>();
            upd.put("status", C.COMPLETED);
            upd.put("otpUsed", true);
            upd.put("handoverBy", Fb.uid());
            upd.put("handoverByName", Session.name(this));
            upd.put("handoverTime", FieldValue.serverTimestamp());
            tr.update(ref, upd);
            return null;
        }).addOnSuccessListener(x -> {
            String child = Fb.s(req, "childName"), g = Fb.s(req, "guardianName");
            String msg = child + " was handed over to " + g + " at " + Fb.fmt(System.currentTimeMillis()) + ".";
            Fb.notifyUser(req.getString("parentId"), "Child handed over", msg);
            Fb.notifyUser(req.getString("guardianId"), "Handover complete", msg);
            Fb.audit("HANDOVER_COMPLETED", "Request " + requestId + ": " + msg);
            toast("Handover confirmed.");
            finish();
        }).addOnFailureListener(e -> failVerification(e.getMessage() == null ? "Verification error." : e.getMessage()));
    }

    /** Failed verification: block handover, create incident, notify parent + staff, write audit log. */
    private void failVerification(String reason) {
        if (req == null) return;
        tvResult.setText("Verification FAILED: " + reason + "\nHandover is blocked.");
        String child = Fb.s(req, "childName");
        Map<String, Object> m = new HashMap<>();
        m.put("type", "FAILED_VERIFICATION");
        m.put("message", reason);
        m.put("reporterId", Fb.uid());
        m.put("reporterName", Session.name(this));
        m.put("reporterRole", C.STAFF);
        m.put("childName", child);
        m.put("parentId", req.getString("parentId"));
        m.put("requestId", requestId);
        m.put("status", C.OPEN);
        m.put("createdAt", FieldValue.serverTimestamp());
        Fb.db().collection(C.INCIDENTS).add(m);
        Fb.notifyUser(req.getString("parentId"), "Handover blocked",
                "Verification failed for " + child + ": " + reason);
        Fb.notifyRole(C.STAFF, "Verification failed", child + ": " + reason);
        Fb.audit("HANDOVER_BLOCKED", "Request " + requestId + ": " + reason);
        btnConfirm.setEnabled(true);
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
