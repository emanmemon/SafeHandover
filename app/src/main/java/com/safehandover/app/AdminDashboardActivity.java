package com.safehandover.app;

import android.content.Intent;

import com.safehandover.app.util.Row;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends BaseDashboardActivity {
    @Override protected String roleTitle() { return "Admin Dashboard"; }

    @Override protected List<Row> menu() {
        List<Row> l = new ArrayList<>();
        l.add(new Row("users", "Manage Users & Permissions", "Enable / disable users, change roles"));
        l.add(new Row("schools", "Manage Schools", "Add and view schools"));
        l.add(new Row("history", "Handover History", "All completed handovers"));
        l.add(new Row("incidents", "Incident Reports", "Emergencies and failed verifications"));
        l.add(new Row("audit", "Audit Logs", "Who did what and when"));
        l.add(new Row("reports", "Reports", "System summary"));
        return l;
    }

    @Override protected void onMenu(String id) {
        switch (id) {
            case "users": RecordListActivity.open(this, "users", "Users"); break;
            case "schools": RecordListActivity.open(this, "schools", "Schools"); break;
            case "history": RecordListActivity.open(this, "history_all", "Handover History"); break;
            case "incidents": RecordListActivity.open(this, "incidents", "Incident Reports"); break;
            case "audit": RecordListActivity.open(this, "audit", "Audit Logs"); break;
            case "reports": startActivity(new Intent(this, ReportsActivity.class)); break;
        }
    }
}
