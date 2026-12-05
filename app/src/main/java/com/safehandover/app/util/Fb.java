package com.safehandover.app.util;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Small Firebase helper: auth, audit log, in-app notifications. */
public final class Fb {
    private Fb() {}

    public static FirebaseAuth auth() { return FirebaseAuth.getInstance(); }
    public static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    public static String uid() {
        FirebaseUser u = auth().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    /** Writes an audit record (who did what and when). */
    public static void audit(String action, String details) {
        Map<String, Object> m = new HashMap<>();
        m.put("userId", uid());
        m.put("action", action);
        m.put("details", details);
        m.put("createdAt", FieldValue.serverTimestamp());
        db().collection(C.AUDIT).add(m);
    }

    /** Creates an in-app notification (a Cloud Function can turn it into an FCM push). */
    public static void notifyUser(String userId, String title, String message) {
        if (userId == null || userId.isEmpty()) return;
        Map<String, Object> m = new HashMap<>();
        m.put("userId", userId);
        m.put("title", title);
        m.put("message", message);
        m.put("read", false);
        m.put("createdAt", FieldValue.serverTimestamp());
        db().collection(C.NOTIFS).add(m);
    }

    /** Notify every user having the given role (e.g. all school staff). */
    public static void notifyRole(String role, String title, String message) {
        db().collection(C.USERS).whereEqualTo("role", role).get().addOnSuccessListener(s -> {
            for (DocumentSnapshot d : s.getDocuments()) notifyUser(d.getId(), title, message);
        });
    }

    public static String s(DocumentSnapshot d, String key) {
        String v = d.getString(key);
        return v == null ? "" : v;
    }

    /** Server timestamp field -> millis (0 if not yet resolved). */
    public static long ts(DocumentSnapshot d, String key) {
        try {
            Timestamp t = d.getTimestamp(key);
            return t == null ? 0 : t.toDate().getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    public static String fmt(long ms) {
        if (ms == 0) return "";
        return new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date(ms));
    }
}
