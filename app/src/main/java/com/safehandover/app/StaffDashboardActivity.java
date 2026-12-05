package com.safehandover.app;

import android.content.Intent;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.safehandover.app.util.Row;

import java.util.ArrayList;
import java.util.List;

public class StaffDashboardActivity extends BaseDashboardActivity {

    private final ActivityResultLauncher<ScanOptions> scanner =
            registerForActivityResult(new ScanContract(), res -> {
                String c = res.getContents();
                if (c == null) return;
                String[] p = c.split("\\|");
                if (p.length == 3 && p[0].equals("SH")) {
                    Intent i = new Intent(this, VerifyPickupActivity.class);
                    i.putExtra("requestId", p[1]);
                    i.putExtra("otp", p[2]);
                    startActivity(i);
                } else {
                    Toast.makeText(this, "Not a valid SafeHandover QR code.", Toast.LENGTH_LONG).show();
                }
            });

    @Override protected String roleTitle() { return "School Staff Dashboard"; }

    @Override protected List<Row> menu() {
        List<Row> l = new ArrayList<>();
        l.add(new Row("pending", "Review Pickup Requests", "Approve or reject pending requests"));
        l.add(new Row("scan", "Scan Guardian QR", "Scan QR and verify handover"));
        l.add(new Row("approved", "Approved Pickups", "Verify manually with OTP"));
        l.add(new Row("history", "Handover Records", "Completed handovers"));
        l.add(new Row("report", "Report Incident", "Create an incident / emergency report"));
        l.add(new Row("incidents", "Incident Log", "Failed verifications and emergencies"));
        l.add(new Row("notifs", "Notifications", "Alerts for staff"));
        return l;
    }

    @Override protected void onMenu(String id) {
        switch (id) {
            case "pending": RecordListActivity.open(this, "requests_staff_pending", "Pending Requests"); break;
            case "scan":
                ScanOptions o = new ScanOptions();
                o.setPrompt("Scan the guardian's QR code");
                o.setBeepEnabled(true);
                o.setOrientationLocked(false);
                scanner.launch(o);
                break;
            case "approved": RecordListActivity.open(this, "requests_staff_approved", "Approved Pickups"); break;
            case "history": RecordListActivity.open(this, "history_all", "Handover Records"); break;
            case "report": startActivity(new Intent(this, EmergencyActivity.class)); break;
            case "incidents": RecordListActivity.open(this, "incidents", "Incident Log"); break;
            case "notifs": RecordListActivity.open(this, "notifs", "Notifications"); break;
        }
    }
}
