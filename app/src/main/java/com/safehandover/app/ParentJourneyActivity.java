package com.safehandover.app;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.ListenerRegistration;
import com.safehandover.app.util.C;
import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Ui;

/** Parent watches the consented journey live on a map. */
public class ParentJourneyActivity extends AppCompatActivity implements OnMapReadyCallback {
    private GoogleMap map;
    private Marker marker;
    private ListenerRegistration reg;
    private String requestId;
    private TextView tvInfo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_parent_journey);
        Ui.header(this, "Safety Journey");
        tvInfo = findViewById(R.id.tvInfo);
        requestId = getIntent().getStringExtra("requestId");
        SupportMapFragment f = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (f != null) f.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap g) {
        map = g;
        reg = Fb.db().collection(C.JOURNEYS).document(requestId).addSnapshotListener((d, e) -> {
            if (e != null || d == null || !d.exists()) {
                tvInfo.setText("Journey has not started yet.");
                return;
            }
            Double lat = d.getDouble("lat");
            Double lng = d.getDouble("lng");
            if (lat == null || lng == null) return;
            LatLng p = new LatLng(lat, lng);
            if (marker == null) marker = map.addMarker(new MarkerOptions().position(p).title("Guardian & child"));
            else marker.setPosition(p);
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(p, 16f));
            tvInfo.setText(Boolean.TRUE.equals(d.getBoolean("active"))
                    ? "Live location (shared with your consent)"
                    : "Journey ended. Last known location shown.");
        });
    }

    @Override
    protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}
