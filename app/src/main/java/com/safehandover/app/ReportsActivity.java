package com.safehandover.app;

import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.Query;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Ui;

/** Simple admin summary report using Firestore count queries. */
public class ReportsActivity extends AppCompatActivity {
    private LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_reports);
        Ui.header(this, "Reports");
        box = findViewById(R.id.container);

        add("Total users", Fb.db().collection(C.USERS));
        add("Parents", Fb.db().collection(C.USERS).whereEqualTo("role", C.PARENT));
        add("Guardians", Fb.db().collection(C.USERS).whereEqualTo("role", C.GUARDIAN));
        add("School staff", Fb.db().collection(C.USERS).whereEqualTo("role", C.STAFF));
        add("Children registered", Fb.db().collection(C.CHILDREN));
        add("Pickup requests", Fb.db().collection(C.REQUESTS));
        add("Pending requests", Fb.db().collection(C.REQUESTS).whereEqualTo("status", C.PENDING));
        add("Completed handovers", Fb.db().collection(C.REQUESTS).whereEqualTo("status", C.COMPLETED));
        add("Incidents", Fb.db().collection(C.INCIDENTS));
        add("Audit log entries", Fb.db().collection(C.AUDIT));
    }

    private void add(String label, Query q) {
        TextView tv = new TextView(this);
        tv.setTextSize(17);
        tv.setTextColor(Color.parseColor("#17323A"));
        tv.setBackgroundColor(Color.WHITE);
        int pad = Ui.dp(this, 16);
        tv.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        tv.setLayoutParams(lp);
        tv.setText(label + ":  …");
        box.addView(tv);
        q.count().get(AggregateSource.SERVER)
                .addOnSuccessListener(r -> tv.setText(label + ":  " + r.getCount()))
                .addOnFailureListener(e -> tv.setText(label + ":  (error)"));
    }
}
