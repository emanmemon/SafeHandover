package com.safehandover.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Spin;
import com.safehandover.app.util.Ui;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CreatePickupActivity extends AppCompatActivity {
    private Spinner spChild, spGuardian, spType;
    private Button btnDate, btnTime;
    private CompoundButton swConsent;
    private final List<DocumentSnapshot> children = new ArrayList<>(), auths = new ArrayList<>();
    private final Calendar cal = Calendar.getInstance();
    private boolean dateSet = false, timeSet = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_create_pickup);
        Ui.header(this, "Create Pickup Request");
        spChild = findViewById(R.id.spChild);
        spGuardian = findViewById(R.id.spGuardian);
        spType = findViewById(R.id.spType);
        btnDate = findViewById(R.id.btnDate);
        btnTime = findViewById(R.id.btnTime);
        swConsent = findViewById(R.id.swConsent);

        spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"One-time", "Scheduled (recurring)"}));

        Spin.load(this, spChild, Fb.db().collection(C.CHILDREN).whereEqualTo("parentId", Fb.uid()),
                d -> Fb.s(d, "name"), children, this::loadGuardians);
        spChild.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { loadGuardians(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        btnDate.setOnClickListener(v -> new DatePickerDialog(this, (view, y, m, day) -> {
            cal.set(Calendar.YEAR, y);
            cal.set(Calendar.MONTH, m);
            cal.set(Calendar.DAY_OF_MONTH, day);
            dateSet = true;
            btnDate.setText(new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(cal.getTime()));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show());

        btnTime.setOnClickListener(v -> new TimePickerDialog(this, (view, h, min) -> {
            cal.set(Calendar.HOUR_OF_DAY, h);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            timeSet = true;
            btnTime.setText(new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(cal.getTime()));
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show());

        findViewById(R.id.btnCreate).setOnClickListener(v -> create());
    }

    private void loadGuardians() {
        if (children.isEmpty()) return;
        DocumentSnapshot c = children.get(spChild.getSelectedItemPosition());
        Spin.load(this, spGuardian, Fb.db().collection(C.AUTHS)
                        .whereEqualTo("parentId", Fb.uid())
                        .whereEqualTo("childId", c.getId())
                        .whereEqualTo("status", C.ACTIVE),
                d -> Fb.s(d, "guardianName") + " (" + Fb.s(d, "relation") + ")", auths, null);
    }

    private void create() {
        if (children.isEmpty()) { toast("Add a child first."); return; }
        if (auths.isEmpty()) { toast("This child has no authorized guardian. Authorize one first."); return; }
        if (!dateSet || !timeSet) { toast("Select pickup date and time."); return; }
        if (cal.getTimeInMillis() < System.currentTimeMillis()) { toast("Pickup time must be in the future."); return; }

        DocumentSnapshot child = children.get(spChild.getSelectedItemPosition());
        DocumentSnapshot auth = auths.get(spGuardian.getSelectedItemPosition());

        Map<String, Object> m = new HashMap<>();
        m.put("parentId", Fb.uid());
        m.put("childId", child.getId());
        m.put("childName", Fb.s(child, "name"));
        m.put("school", Fb.s(child, "school"));
        m.put("authId", auth.getId());
        m.put("guardianId", Fb.s(auth, "guardianId"));
        m.put("guardianName", Fb.s(auth, "guardianName"));
        m.put("guardianPhoto", Fb.s(auth, "photoData"));
        m.put("type", spType.getSelectedItem().toString());
        m.put("pickupAt", cal.getTimeInMillis());
        m.put("pickupDisplay", Fb.fmt(cal.getTimeInMillis()));
        m.put("locationConsent", swConsent.isChecked());
        m.put("status", C.PENDING);
        m.put("otpUsed", false);
        m.put("createdAt", FieldValue.serverTimestamp());

        Fb.db().collection(C.REQUESTS).add(m).addOnSuccessListener(r -> {
            Fb.notifyRole(C.STAFF, "New pickup request",
                    Fb.s(child, "name") + " pickup is waiting for review.");
            Fb.audit("REQUEST_CREATED", Fb.s(child, "name") + " / " + Fb.s(auth, "guardianName"));
            toast("Pickup request sent to school staff.");
            finish();
        }).addOnFailureListener(e -> toast(e.getMessage()));
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
