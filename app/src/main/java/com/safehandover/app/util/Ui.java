package com.safehandover.app.util;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.safehandover.app.R;

public final class Ui {
    private Ui() {}

    /** Sets title and back-button of the shared teal header. */
    public static void header(Activity a, String title) {
        TextView t = a.findViewById(R.id.tvTitle);
        if (t != null) t.setText(title);
        View b = a.findViewById(R.id.btnBack);
        if (b != null) b.setOnClickListener(v -> a.finish());
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
