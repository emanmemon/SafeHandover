package com.safehandover.app;

import android.content.Intent;

import com.safehandover.app.util.Row;

import java.util.ArrayList;
import java.util.List;

public class ParentDashboardActivity extends BaseDashboardActivity {
    @Override protected String roleTitle() { return "Parent Dashboard"; }

    @Override protected List<Row> menu() {
        List<Row> l = new ArrayList<>();
        l.add(new Row("status", "Child Safety Status", "Latest pickup & handover status"));
        l.add(new Row("children", "My Children", "View registered children"));
        l.add(new Row("addChild", "Add Child", "Register a new child profile"));
        l.add(new Row("guardians", "Authorized Guardians", "View or revoke guardians"));
        l.add(new Row("addGuardian", "Authorize New Guardian", "Approve a guardian with photo"));
        l.add(new Row("request", "Create Pickup Request", "One-time or scheduled pickup"));
        l.add(new Row("history", "Handover History", "Completed handovers"));
        l.add(new Row("sos", "Emergency / SOS", "Send an urgent alert to the school"));
        l.add(new Row("notifs", "Alerts & Notifications", "Pickup status and emergency reports"));
        return l;
    }

    @Override protected void onMenu(String id) {
        switch (id) {
            case "status": RecordListActivity.open(this, "requests_parent", "Child Safety Status"); break;
            case "children": RecordListActivity.open(this, "children", "My Children"); break;
            case "addChild": startActivity(new Intent(this, AddChildActivity.class)); break;
            case "guardians": RecordListActivity.open(this, "auths", "Authorized Guardians"); break;
            case "addGuardian": startActivity(new Intent(this, AuthorizeGuardianActivity.class)); break;
            case "request": startActivity(new Intent(this, CreatePickupActivity.class)); break;
            case "history": RecordListActivity.open(this, "history_parent", "Handover History"); break;
            case "sos": startActivity(new Intent(this, EmergencyActivity.class)); break;
            case "notifs": RecordListActivity.open(this, "notifs", "Notifications"); break;
        }
    }
}
