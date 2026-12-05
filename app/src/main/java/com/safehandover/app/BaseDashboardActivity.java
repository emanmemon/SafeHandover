package com.safehandover.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.safehandover.app.util.Nav;
import com.safehandover.app.util.Row;
import com.safehandover.app.util.RowAdapter;
import com.safehandover.app.util.Session;

import java.util.List;

/** Shared layout for the four role-based dashboards. */
public abstract class BaseDashboardActivity extends AppCompatActivity {

    protected abstract String roleTitle();
    protected abstract List<Row> menu();
    protected abstract void onMenu(String id);

    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_dashboard);
        ((TextView) findViewById(R.id.tvRole)).setText(roleTitle());
        ((TextView) findViewById(R.id.tvWelcome)).setText("Welcome, " + Session.name(this));

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new RowAdapter(menu(), r -> onMenu(r.id)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> Nav.logout(this));

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
