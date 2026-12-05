package com.safehandover.app.util;

import android.graphics.Color;

/** App-wide constants. */
public final class C {
    private C() {}

    // Roles
    public static final String PARENT = "parent", GUARDIAN = "guardian", STAFF = "staff", ADMIN = "admin";
    // Demo access codes (prototype only - real admin/staff accounts should be created by the backend)
    public static final String STAFF_CODE = "STAFF2026", ADMIN_CODE = "ADMIN2026";

    // Firestore collections
    public static final String USERS = "users", CHILDREN = "children", AUTHS = "authorizations",
            REQUESTS = "pickupRequests", INCIDENTS = "incidents", AUDIT = "auditLogs",
            NOTIFS = "notifications", JOURNEYS = "journeys", SCHOOLS = "schools";

    // Statuses
    public static final String PENDING = "PENDING", APPROVED = "APPROVED", REJECTED = "REJECTED",
            COMPLETED = "COMPLETED", CANCELLED = "CANCELLED", ACTIVE = "ACTIVE",
            REVOKED = "REVOKED", OPEN = "OPEN";

    public static int statusColor(String s) {
        if (s == null) return Color.GRAY;
        switch (s) {
            case ACTIVE:
            case APPROVED:
                return Color.parseColor("#00838F");
            case COMPLETED:
                return Color.parseColor("#2E7D32");
            case PENDING:
            case OPEN:
                return Color.parseColor("#EF6C00");
            case REJECTED:
            case CANCELLED:
            case REVOKED:
            case "DISABLED":
                return Color.parseColor("#C62828");
            default:
                return Color.GRAY;
        }
    }
}
