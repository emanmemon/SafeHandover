package com.safehandover.app;

import android.content.Intent;

import com.safehandover.app.util.Row;

import java.util.ArrayList;
import java.util.List;

public class GuardianDashboardActivity extends BaseDashboardActivity {
    @Override protected String roleTitle() { return "Guardian Dashboard"; }

    @Override protected List<Row> menu() {
        List<Row> l = new ArrayList<>();
        l.add(new Row("requests", "My Authorized Pickups", "View pickups, show QR / OTP, check status"));
        l.add(new Row("sos", "Emergency / SOS", "Alert the parent and school"));
        l.add(new Row("notifs", "Notifications", "Pickup updates"));
        return l;
    }

    @Override protected void onMenu(String id) {
        switch (id) {
            case "requests": RecordListActivity.open(this, "requests_guardian", "My Authorized Pickups"); break;
            case "sos": startActivity(new Intent(this, EmergencyActivity.class)); break;
            case "notifs": RecordListActivity.open(this, "notifs", "Notifications"); break;
        }
    }
}
