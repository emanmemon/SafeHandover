package com.safehandover.app;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Spin;
import com.safehandover.app.util.Ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddChildActivity extends AppCompatActivity {
    private EditText etName, etGrade;
    private Spinner spSchool;
    private final List<DocumentSnapshot> schools = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_add_child);
        Ui.header(this, "Add Child");
        etName = findViewById(R.id.etName);
        etGrade = findViewById(R.id.etGrade);
        spSchool = findViewById(R.id.spSchool);

        Spin.load(this, spSchool, Fb.db().collection(C.SCHOOLS), d -> Fb.s(d, "name"), schools, () -> {
            if (schools.isEmpty()) {
                spSchool.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                        new String[]{"Default School"}));
            }
        });
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void save() {
        String name = etName.getText().toString().trim();
        String grade = etGrade.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Enter the child's name.", Toast.LENGTH_SHORT).show();
            return;
        }
        String school = schools.isEmpty() ? "Default School"
                : Fb.s(schools.get(spSchool.getSelectedItemPosition()), "name");
        Map<String, Object> m = new HashMap<>();
        m.put("parentId", Fb.uid());
        m.put("name", name);
        m.put("grade", grade);
        m.put("school", school);
        m.put("createdAt", FieldValue.serverTimestamp());
        Fb.db().collection(C.CHILDREN).add(m).addOnSuccessListener(r -> {
            Fb.audit("CHILD_ADDED", name);
            Toast.makeText(this, "Child added.", Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
