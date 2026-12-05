package com.safehandover.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Session;
import com.safehandover.app.util.Spin;
import com.safehandover.app.util.Ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Emergency / SOS / incident report for parent, guardian and staff. */
public class EmergencyActivity extends AppCompatActivity {
    private Spinner spType, spChild;
    private EditText etMsg;
    private String role;
    private final List<DocumentSnapshot> opts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_emergency);
        Ui.header(this, "Emergency / Incident Report");
        spType = findViewById(R.id.spType);
        spChild = findViewById(R.id.spChild);
        etMsg = findViewById(R.id.etMsg);
        role = Session.role(this);

        spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Emergency / SOS", "Suspicious person", "Late / missing pickup", "Other"}));

        String uid = Fb.uid();
        if (C.PARENT.equals(role)) {
            Spin.load(this, spChild, Fb.db().collection(C.CHILDREN).whereEqualTo("parentId", uid),
                    d -> Fb.s(d, "name"), opts, null);
        } else if (C.GUARDIAN.equals(role)) {
            Spin.load(this, spChild, Fb.db().collection(C.AUTHS).whereEqualTo("guardianId", uid)
                            .whereEqualTo("status", C.ACTIVE),
                    d -> Fb.s(d, "childName"), opts, null);
        } else {
            spChild.setVisibility(View.GONE);
            findViewById(R.id.tvChildLbl).setVisibility(View.GONE);
        }
        findViewById(R.id.btnSend).setOnClickListener(v -> send());
    }

    private void send() {
        String type = spType.getSelectedItem().toString();
        String msg = etMsg.getText().toString().trim();
        if (msg.isEmpty()) {
            Toast.makeText(this, "Describe the situation.", Toast.LENGTH_SHORT).show();
            return;
        }
        String cn = "";
        String pid = null;
        if (spChild.getVisibility() == View.VISIBLE && !opts.isEmpty()) {
            DocumentSnapshot d = opts.get(spChild.getSelectedItemPosition());
            if (C.PARENT.equals(role)) { cn = Fb.s(d, "name"); pid = Fb.uid(); }
            else { cn = Fb.s(d, "childName"); pid = d.getString("parentId"); }
        }
        final String childName = cn, parentId = pid;

        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("message", msg);
        m.put("reporterId", Fb.uid());
        m.put("reporterName", Session.name(this));
        m.put("reporterRole", role);
        m.put("childName", childName);
        m.put("parentId", parentId);
        m.put("status", C.OPEN);
        m.put("createdAt", FieldValue.serverTimestamp());

        Fb.db().collection(C.INCIDENTS).add(m).addOnSuccessListener(r -> {
            String title = "ALERT: " + type;
            String body = Session.name(this) + " (" + role + ")"
                    + (childName.isEmpty() ? "" : " – " + childName) + ": " + msg;
            if (C.PARENT.equals(role)) {
                Fb.notifyRole(C.STAFF, title, body);
                Fb.notifyRole(C.ADMIN, title, body);
            } else if (C.GUARDIAN.equals(role)) {
                Fb.notifyUser(parentId, title, body);
                Fb.notifyRole(C.STAFF, title, body);
            } else {
                Fb.notifyRole(C.ADMIN, title, body);
            }
            Fb.audit("INCIDENT_REPORTED", type + ": " + msg);
            Toast.makeText(this, "Alert sent.", Toast.LENGTH_LONG).show();
            finish();
        }).addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
