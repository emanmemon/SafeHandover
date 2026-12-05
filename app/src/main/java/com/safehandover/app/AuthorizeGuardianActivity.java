package com.safehandover.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Spin;
import com.safehandover.app.util.Ui;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Parent authorizes a registered guardian for a child (with guardian photo for staff checking). */
public class AuthorizeGuardianActivity extends AppCompatActivity {
    private Spinner spChild;
    private EditText etEmail, etRelation;
    private ImageView ivPhoto;
    private Button btnSave;
    private Uri photoUri;
    private final List<DocumentSnapshot> children = new ArrayList<>();

    private final ActivityResultLauncher<String> picker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    photoUri = uri;
                    ivPhoto.setImageURI(uri);
                }
            });

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_authorize_guardian);
        Ui.header(this, "Authorize Guardian");
        spChild = findViewById(R.id.spChild);
        etEmail = findViewById(R.id.etEmail);
        etRelation = findViewById(R.id.etRelation);
        ivPhoto = findViewById(R.id.ivPhoto);
        btnSave = findViewById(R.id.btnSave);

        Spin.load(this, spChild, Fb.db().collection(C.CHILDREN).whereEqualTo("parentId", Fb.uid()),
                d -> Fb.s(d, "name"), children, null);
        findViewById(R.id.btnPick).setOnClickListener(v -> picker.launch("image/*"));
        btnSave.setOnClickListener(v -> save());
    }

    private void save() {
        String email = etEmail.getText().toString().trim().toLowerCase();
        String relation = etRelation.getText().toString().trim();
        if (children.isEmpty()) { toast("Add a child first."); return; }
        if (email.isEmpty()) { toast("Enter the guardian's registered email."); return; }
        if (photoUri == null) { toast("Please select the guardian's photo (needed for staff photo check)."); return; }

        btnSave.setEnabled(false);
        DocumentSnapshot child = children.get(spChild.getSelectedItemPosition());

        Fb.db().collection(C.USERS).whereEqualTo("email", email).whereEqualTo("role", C.GUARDIAN)
                .limit(1).get().addOnSuccessListener(q -> {
                    if (q.isEmpty()) {
                        btnSave.setEnabled(true);
                        toast("No guardian account found with this email. Ask them to register first.");
                        return;
                    }
                    DocumentSnapshot g = q.getDocuments().get(0);
                    uploadThenSave(child, g, relation);
                }).addOnFailureListener(e -> { btnSave.setEnabled(true); toast(e.getMessage()); });
    }

    private void uploadThenSave(DocumentSnapshot child, DocumentSnapshot guardian, String relation) {
        String photoData;
        try {
            photoData = encodePhoto(photoUri);
        } catch (Exception e) {
            btnSave.setEnabled(true);
            toast("Could not read the photo: " + e.getMessage());
            return;
        }
        Map<String, Object> m = new HashMap<>();
        m.put("parentId", Fb.uid());
        m.put("childId", child.getId());
        m.put("childName", Fb.s(child, "name"));
        m.put("guardianId", guardian.getId());
        m.put("guardianName", Fb.s(guardian, "name"));
        m.put("guardianEmail", Fb.s(guardian, "email"));
        m.put("relation", relation);
        m.put("photoData", photoData);
        m.put("status", C.ACTIVE);
        m.put("createdAt", FieldValue.serverTimestamp());
        Fb.db().collection(C.AUTHS).add(m).addOnSuccessListener(r -> {
            Fb.notifyUser(guardian.getId(), "You were authorized",
                    "You can now pick up " + Fb.s(child, "name") + " when a request is approved.");
            Fb.audit("GUARDIAN_AUTHORIZED", Fb.s(guardian, "name") + " for " + Fb.s(child, "name"));
            toast("Guardian authorized.");
            finish();
        }).addOnFailureListener(e -> { btnSave.setEnabled(true); toast(e.getMessage()); });
    }

    /** Shrinks the photo (max 360 px, JPEG 70%) and returns it as Base64 so it fits in Firestore (no Storage needed). */
    private String encodePhoto(Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > 1000) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bmp == null) throw new Exception("unsupported image");
        float scale = Math.min(1f, 360f / Math.max(bmp.getWidth(), bmp.getHeight()));
        Bitmap small = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * scale),
                Math.round(bmp.getHeight() * scale), true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        small.compress(Bitmap.CompressFormat.JPEG, 70, out);
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
