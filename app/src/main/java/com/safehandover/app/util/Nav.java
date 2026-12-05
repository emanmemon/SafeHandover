package com.safehandover.app.util;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.google.firebase.messaging.FirebaseMessaging;
import com.safehandover.app.AdminDashboardActivity;
import com.safehandover.app.GuardianDashboardActivity;
import com.safehandover.app.LoginActivity;
import com.safehandover.app.ParentDashboardActivity;
import com.safehandover.app.StaffDashboardActivity;

/** Role-based routing after login. */
public final class Nav {
    private Nav() {}

    public static void goHome(Activity a) {
        String uid = Fb.uid();
        if (uid == null) {
            a.startActivity(new Intent(a, LoginActivity.class));
            a.finish();
            return;
        }
        Fb.db().collection(C.USERS).document(uid).get().addOnSuccessListener(d -> {
            if (!d.exists()) {
                Toast.makeText(a, "User profile not found.", Toast.LENGTH_LONG).show();
                logout(a);
                return;
            }
            Boolean active = d.getBoolean("active");
            if (active != null && !active) {
                Toast.makeText(a, "Your account has been disabled by the admin.", Toast.LENGTH_LONG).show();
                logout(a);
                return;
            }
            String role = Fb.s(d, "role");
            Session.save(a, Fb.s(d, "name"), role);
            Class<?> target;
            switch (role) {
                case C.PARENT: target = ParentDashboardActivity.class; break;
                case C.STAFF: target = StaffDashboardActivity.class; break;
                case C.GUARDIAN: target = GuardianDashboardActivity.class; break;
                case C.ADMIN: target = AdminDashboardActivity.class; break;
                default: target = LoginActivity.class;
            }
            saveToken();
            a.startActivity(new Intent(a, target));
            a.finish();
        }).addOnFailureListener(e -> {
            Toast.makeText(a, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            logout(a);
        });
    }

    public static void logout(Activity a) {
        Fb.auth().signOut();
        Session.clear(a);
        Intent i = new Intent(a, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    private static void saveToken() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(t -> {
            String uid = Fb.uid();
            if (uid != null) Fb.db().collection(C.USERS).document(uid).update("fcmToken", t);
        });
    }
}
