package com.safehandover.app.util;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

/** Fills a Spinner from a Firestore query and keeps the matching documents. */
public final class Spin {
    private Spin() {}

    public interface Label { String of(DocumentSnapshot d); }

    public static void load(Context c, Spinner sp, Query q, Label label,
                            List<DocumentSnapshot> out, Runnable done) {
        q.get().addOnSuccessListener(s -> {
            out.clear();
            List<String> names = new ArrayList<>();
            for (DocumentSnapshot d : s.getDocuments()) {
                out.add(d);
                names.add(label.of(d));
            }
            sp.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, names));
            if (done != null) done.run();
        }).addOnFailureListener(e -> {
            out.clear();
            sp.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, new ArrayList<String>()));
            if (done != null) done.run();
        });
    }
}
