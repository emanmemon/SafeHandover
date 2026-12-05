package com.safehandover.app.util;

/** One line in a list (used by dashboards and record lists). */
public class Row {
    public final String id, title, subtitle, status;
    public final long sort;

    public Row(String id, String title, String subtitle, String status, long sort) {
        this.id = id; this.title = title; this.subtitle = subtitle; this.status = status; this.sort = sort;
    }

    public Row(String id, String title, String subtitle) {
        this(id, title, subtitle, "", 0);
    }
}
