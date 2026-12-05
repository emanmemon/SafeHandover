package com.safehandover.app;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Query;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Row;
import com.safehandover.app.util.RowAdapter;
import com.safehandover.app.util.Ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One generic list screen used for children, guardians, requests, history, alerts, logs, users... */
public class RecordListActivity extends AppCompatActivity {

    private String mode;
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, DocumentSnapshot> docs = new HashMap<>();
    private RowAdapter adapter;
    private TextView tvEmpty;

    public static void open(Context c, String mode, String title) {
        Intent i = new Intent(c, RecordListActivity.class);
        i.putExtra("mode", mode);
        i.putExtra("title", title);
        c.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_list);
        mode = getIntent().getStringExtra("mode");
        Ui.header(this, getIntent().getStringExtra("title"));
        tvEmpty = findViewById(R.id.tvEmpty);

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RowAdapter(rows, this::onRowClick);
        rv.setAdapter(adapter);

        ExtendedFloatingActionButton fab = findViewById(R.id.fab);
        if ("schools".equals(mode)) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v -> addSchool());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    // ------------------------------------------------------------ queries
    private Query query() {
        String uid = Fb.uid();
        switch (mode) {
            case "children": return Fb.db().collection(C.CHILDREN).whereEqualTo("parentId", uid);
            case "auths": return Fb.db().collection(C.AUTHS).whereEqualTo("parentId", uid);
            case "requests_parent":
            case "history_parent": return Fb.db().collection(C.REQUESTS).whereEqualTo("parentId", uid);
            case "requests_staff_pending": return Fb.db().collection(C.REQUESTS).whereEqualTo("status", C.PENDING);
            case "requests_staff_approved": return Fb.db().collection(C.REQUESTS).whereEqualTo("status", C.APPROVED);
            case "requests_guardian": return Fb.db().collection(C.REQUESTS).whereEqualTo("guardianId", uid);
            case "history_all": return Fb.db().collection(C.REQUESTS).whereEqualTo("status", C.COMPLETED);
            case "notifs": return Fb.db().collection(C.NOTIFS).whereEqualTo("userId", uid);
            case "incidents": return Fb.db().collection(C.INCIDENTS).orderBy("createdAt", Query.Direction.DESCENDING).limit(200);
            case "audit": return Fb.db().collection(C.AUDIT).orderBy("createdAt", Query.Direction.DESCENDING).limit(200);
            case "users": return Fb.db().collection(C.USERS);
            case "schools": return Fb.db().collection(C.SCHOOLS);
            default: return Fb.db().collection(C.REQUESTS).whereEqualTo("parentId", uid);
        }
    }

    private void load() {
        query().get().addOnSuccessListener(snap -> {
            rows.clear();
            docs.clear();
            for (DocumentSnapshot d : snap.getDocuments()) {
                if ("history_parent".equals(mode) && !C.COMPLETED.equals(d.getString("status"))) continue;
                docs.put(d.getId(), d);
                rows.add(toRow(d));
            }
            Collections.sort(rows, (a, c) -> Long.compare(c.sort, a.sort));
            adapter.notifyDataSetChanged();
            tvEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private Row toRow(DocumentSnapshot d) {
        long created = Fb.ts(d, "createdAt");
        String id = d.getId();
        switch (mode) {
            case "children":
                return new Row(id, Fb.s(d, "name"), Fb.s(d, "grade") + " • " + Fb.s(d, "school"), "", created);
            case "auths":
                return new Row(id, Fb.s(d, "guardianName") + "  →  " + Fb.s(d, "childName"),
                        Fb.s(d, "relation") + " • " + Fb.s(d, "guardianEmail"), Fb.s(d, "status"), created);
            case "notifs":
                return new Row(id, Fb.s(d, "title"), Fb.s(d, "message") + "\n" + Fb.fmt(created), "", created);
            case "incidents":
                return new Row(id, Fb.s(d, "type") + " – " + Fb.s(d, "reporterName"),
                        Fb.s(d, "message") + "\nChild: " + Fb.s(d, "childName") + "\n" + Fb.fmt(created),
                        Fb.s(d, "status"), created);
            case "audit":
                return new Row(id, Fb.s(d, "action"), Fb.s(d, "details") + "\n" + Fb.fmt(created), "", created);
            case "users": {
                Boolean active = d.getBoolean("active");
                return new Row(id, Fb.s(d, "name") + " (" + Fb.s(d, "role") + ")", Fb.s(d, "email"),
                        active == null || active ? C.ACTIVE : "DISABLED", created);
            }
            case "schools":
                return new Row(id, Fb.s(d, "name"), Fb.s(d, "address"), "", created);
            default: {
                String sub = "Guardian: " + Fb.s(d, "guardianName") + "\nPickup: " + Fb.s(d, "pickupDisplay")
                        + " • " + Fb.s(d, "type");
                long done = Fb.ts(d, "handoverTime");
                if (done > 0) sub += "\nHanded over: " + Fb.fmt(done);
                return new Row(id, "Pickup: " + Fb.s(d, "childName"), sub, Fb.s(d, "status"), created);
            }
        }
    }

    // ------------------------------------------------------------ clicks
    private void onRowClick(Row r) {
        DocumentSnapshot d = docs.get(r.id);
        if (d == null) return;
        switch (mode) {
            case "auths": if (C.ACTIVE.equals(d.getString("status"))) confirmRevoke(d); break;
            case "requests_parent": parentRequestMenu(d); break;
            case "requests_staff_pending": reviewMenu(d); break;
            case "requests_staff_approved": openActivity(VerifyPickupActivity.class, d.getId()); break;
            case "requests_guardian": openActivity(GuardianPickupActivity.class, d.getId()); break;
            case "users": userMenu(d); break;
        }
    }

    private void openActivity(Class<?> c, String requestId) {
        Intent i = new Intent(this, c);
        i.putExtra("requestId", requestId);
        startActivity(i);
    }

    private void confirmRevoke(DocumentSnapshot d) {
        new AlertDialog.Builder(this)
                .setTitle("Revoke guardian?")
                .setMessage(Fb.s(d, "guardianName") + " will no longer be allowed to pick up " + Fb.s(d, "childName") + ".")
                .setPositiveButton("Revoke", (dlg, w) ->
                        Fb.db().collection(C.AUTHS).document(d.getId())
                                .update("status", C.REVOKED, "revokedAt", FieldValue.serverTimestamp())
                                .addOnSuccessListener(x -> {
                                    Fb.notifyUser(d.getString("guardianId"), "Authorization revoked",
                                            "You are no longer authorized to pick up " + Fb.s(d, "childName") + ".");
                                    Fb.audit("GUARDIAN_REVOKED", Fb.s(d, "guardianName") + " / " + Fb.s(d, "childName"));
                                    load();
                                }))
                .setNegativeButton("Cancel", null).show();
    }

    private void parentRequestMenu(DocumentSnapshot d) {
        String st = Fb.s(d, "status");
        List<String> opts = new ArrayList<>();
        if (C.PENDING.equals(st) || C.APPROVED.equals(st)) opts.add("Cancel request");
        if (C.COMPLETED.equals(st) && Boolean.TRUE.equals(d.getBoolean("locationConsent"))) opts.add("Track journey");
        if (opts.isEmpty()) return;
        new AlertDialog.Builder(this).setTitle("Pickup: " + Fb.s(d, "childName"))
                .setItems(opts.toArray(new String[0]), (dlg, w) -> {
                    if (opts.get(w).startsWith("Cancel")) setStatus(d, C.CANCELLED);
                    else openActivity(ParentJourneyActivity.class, d.getId());
                }).show();
    }

    private void reviewMenu(DocumentSnapshot d) {
        new AlertDialog.Builder(this)
                .setTitle("Review: " + Fb.s(d, "childName"))
                .setMessage("Guardian: " + Fb.s(d, "guardianName") + "\nPickup: " + Fb.s(d, "pickupDisplay"))
                .setPositiveButton("Approve", (dlg, w) -> setStatus(d, C.APPROVED))
                .setNegativeButton("Reject", (dlg, w) -> setStatus(d, C.REJECTED))
                .setNeutralButton("Close", null).show();
    }

    private void setStatus(DocumentSnapshot d, String st) {
        Fb.db().collection(C.REQUESTS).document(d.getId())
                .update("status", st, "updatedBy", Fb.uid(), "updatedAt", FieldValue.serverTimestamp())
                .addOnSuccessListener(x -> {
                    String child = Fb.s(d, "childName");
                    String msg = "Pickup request for " + child + " is now " + st + ".";
                    Fb.notifyUser(d.getString("parentId"), "Pickup " + st.toLowerCase(), msg);
                    Fb.notifyUser(d.getString("guardianId"), "Pickup " + st.toLowerCase(), msg);
                    Fb.audit("REQUEST_" + st, "Request " + d.getId() + " for " + child);
                    load();
                }).addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void userMenu(DocumentSnapshot d) {
        Boolean active = d.getBoolean("active");
        boolean isActive = active == null || active;
        String[] items = {isActive ? "Disable account" : "Enable account",
                "Set role: Parent", "Set role: Guardian", "Set role: School Staff", "Set role: Admin"};
        String[] roles = {null, C.PARENT, C.GUARDIAN, C.STAFF, C.ADMIN};
        new AlertDialog.Builder(this).setTitle(Fb.s(d, "name")).setItems(items, (dlg, w) -> {
            Map<String, Object> upd = new HashMap<>();
            if (w == 0) upd.put("active", !isActive); else upd.put("role", roles[w]);
            Fb.db().collection(C.USERS).document(d.getId()).update(upd).addOnSuccessListener(x -> {
                Fb.audit("USER_UPDATED", Fb.s(d, "email") + " -> " + upd);
                load();
            });
        }).show();
    }

    private void addSchool() {
        EditText et = new EditText(this);
        et.setHint("School name");
        new AlertDialog.Builder(this).setTitle("Add school").setView(et)
                .setPositiveButton("Save", (dlg, w) -> {
                    String n = et.getText().toString().trim();
                    if (n.isEmpty()) return;
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", n);
                    m.put("address", "");
                    m.put("createdAt", FieldValue.serverTimestamp());
                    Fb.db().collection(C.SCHOOLS).add(m).addOnSuccessListener(x -> {
                        Fb.audit("SCHOOL_ADDED", n);
                        load();
                    });
                }).setNegativeButton("Cancel", null).show();
    }
}
