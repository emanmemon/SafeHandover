package com.safehandover.app;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FieldValue;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Nav;
import com.safehandover.app.util.Ui;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    private static final String[] LABELS = {"Parent", "Guardian", "School Staff", "Admin"};
    private static final String[] KEYS = {C.PARENT, C.GUARDIAN, C.STAFF, C.ADMIN};

    private EditText etName, etEmail, etPhone, etPass, etCode;
    private Spinner spRole;
    private ProgressBar pb;
    private Button btn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_register);
        Ui.header(this, "Create Account");

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPass = findViewById(R.id.etPass);
        etCode = findViewById(R.id.etCode);
        spRole = findViewById(R.id.spRole);
        pb = findViewById(R.id.pb);
        btn = findViewById(R.id.btnRegister);

        spRole.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, LABELS));
        View tilCode = findViewById(R.id.tilCode);
        spRole.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                tilCode.setVisibility(pos >= 2 ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        btn.setOnClickListener(v -> register());
        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());
    }

    private void register() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim().toLowerCase();
        String phone = etPhone.getText().toString().trim();
        String pass = etPass.getText().toString();
        String code = etCode.getText().toString().trim();
        String role = KEYS[spRole.getSelectedItemPosition()];

        if (name.isEmpty() || email.isEmpty() || pass.length() < 6) {
            toast("Fill all fields (password min 6 characters).");
            return;
        }
        if (role.equals(C.STAFF) && !code.equals(C.STAFF_CODE)) { toast("Invalid staff access code."); return; }
        if (role.equals(C.ADMIN) && !code.equals(C.ADMIN_CODE)) { toast("Invalid admin access code."); return; }

        pb.setVisibility(View.VISIBLE);
        btn.setEnabled(false);
        Fb.auth().createUserWithEmailAndPassword(email, pass).addOnSuccessListener(r -> {
            String uid = r.getUser().getUid();
            Map<String, Object> m = new HashMap<>();
            m.put("name", name);
            m.put("email", email);
            m.put("phone", phone);
            m.put("role", role);
            m.put("active", true);
            m.put("createdAt", FieldValue.serverTimestamp());
            Fb.db().collection(C.USERS).document(uid).set(m).addOnSuccessListener(x -> {
                Fb.audit("REGISTER", "New " + role + " account: " + email);
                Nav.goHome(this);
            }).addOnFailureListener(this::fail);
        }).addOnFailureListener(this::fail);
    }

    private void fail(Exception e) {
        pb.setVisibility(View.GONE);
        btn.setEnabled(true);
        toast(e.getMessage());
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
