// language: Java, file: MainActivity.java, target: Android 7+ (API 24 → 37)
package com.kalender.ri;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final String[] BULAN = {
        "Januari","Februari","Maret","April","Mei","Juni",
        "Juli","Agustus","September","Oktober","November","Desember"
    };
    private static final String[] HARI = {"Min","Sen","Sel","Rab","Kam","Jum","Sab"};

    private final Map<String, String> libur = new HashMap<>();
    private Calendar shown = Calendar.getInstance();
    private LinearLayout root;
    private LinearLayout calendarContainer;
    private TextView title;
    private TextView todayInfo;
    private TextView countdownInfo;
    private TextView liburInfo;
    private GestureDetector gesture;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        seedLibur();

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 48, 24, 24);
        root.setBackgroundColor(Color.WHITE);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);

        Button prev = makeBtn("◀");
        prev.setOnClickListener(v -> { shown.add(Calendar.MONTH, -1); render(); });

        title = new TextView(this);
        title.setTextSize(20f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1B1F"));
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        Button next = makeBtn("▶");
        next.setOnClickListener(v -> { shown.add(Calendar.MONTH, 1); render(); });

        nav.addView(prev);
        nav.addView(title);
        nav.addView(next);
        root.addView(nav);

        todayInfo = new TextView(this);
        todayInfo.setTextSize(14f);
        todayInfo.setTextColor(Color.parseColor("#1C1B1F"));
        todayInfo.setPadding(0, 16, 0, 4);
        root.addView(todayInfo);

        countdownInfo = new TextView(this);
        countdownInfo.setTextSize(13f);
        countdownInfo.setTextColor(Color.parseColor("#B3261E"));
        countdownInfo.setPadding(0, 0, 0, 12);
        root.addView(countdownInfo);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));

        calendarContainer = new LinearLayout(this);
        calendarContainer.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(calendarContainer);
        root.addView(scroll);

        gesture = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 80;
            private static final int SWIPE_VELOCITY = 120;

            @Override
            public boolean onDown(MotionEvent e) { return true; }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy)
                        && Math.abs(dx) > SWIPE_THRESHOLD
                        && Math.abs(vx) > SWIPE_VELOCITY) {
                    if (dx < 0) shown.add(Calendar.MONTH, 1);
                    else shown.add(Calendar.MONTH, -1);
                    render();
                    return true;
                }
                return false;
            }
        });
        scroll.setOnTouchListener((v, e) -> {
            gesture.onTouchEvent(e);
            return false;
        });

        liburInfo = new TextView(this);
        liburInfo.setTextSize(13f);
        liburInfo.setTextColor(Color.parseColor("#7A757F"));
        liburInfo.setPadding(0, 16, 0, 8);
        root.addView(liburInfo);

        setContentView(root);
        render();
    }

    private Button makeBtn(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#1C1B1F"));
        b.setBackgroundColor(Color.parseColor("#F3EDF7"));
        return b;
    }

    private void render() {
        title.setText(BULAN[shown.get(Calendar.MONTH)] + " " + shown.get(Calendar.YEAR));

        Calendar now = Calendar.getInstance();
        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String todayKey = keyFmt.format(now.getTime());

        SimpleDateFormat fullFmt = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id","ID"));
        String todayLabel = fullFmt.format(now.getTime());
        String todayLibur = libur.get(todayKey);
        todayInfo.setText(todayLibur != null
            ? todayLabel + " — " + todayLibur
            : todayLabel);

        countdownInfo.setText(buildCountdown(todayKey));

        calendarContainer.removeAllViews();

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(7);
        grid.setPadding(0, 8, 0, 0);

        for (String h : HARI) {
            TextView tv = new TextView(this);
            tv.setText(h);
            tv.setTextSize(12f);
            tv.setGravity(Gravity.CENTER);
            tv.setTextColor(h.equals("Min") || h.equals("Sab")
                ? Color.parseColor("#B3261E")
                : Color.parseColor("#7A757F"));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            tv.setLayoutParams(lp);
            grid.addView(tv);
        }

        Calendar c = (Calendar) shown.clone();
        c.set(Calendar.DAY_OF_MONTH, 1);
        int firstDow = c.get(Calendar.DAY_OF_WEEK) - 1;
        int maxDay = c.getActualMaximum(Calendar.DAY_OF_MONTH);

        StringBuilder liburBulanIni = new StringBuilder();

        for (int i = 0; i < firstDow; i++) grid.addView(emptyCell());

        for (int d = 1; d <= maxDay; d++) {
            c.set(Calendar.DAY_OF_MONTH, d);
            String key = keyFmt.format(c.getTime());
            boolean isLibur = libur.containsKey(key);
            boolean isToday = key.equals(todayKey);
            boolean weekend = c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                           || c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY;

            TextView tv = new TextView(this);
            tv.setText(String.valueOf(d));
            tv.setTextSize(15f);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, 20, 0, 20);

            if (isToday) {
                tv.setBackgroundColor(Color.parseColor("#EADDFF"));
                tv.setTypeface(null, Typeface.BOLD);
                tv.setTextColor(Color.parseColor("#1C1B1F"));
            } else if (isLibur) {
                tv.setBackgroundColor(Color.parseColor("#FFDAD6"));
                tv.setTextColor(Color.parseColor("#B3261E"));
            } else if (weekend) {
                tv.setTextColor(Color.parseColor("#B3261E"));
            } else {
                tv.setTextColor(Color.parseColor("#1C1B1F"));
            }

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            tv.setLayoutParams(lp);
            grid.addView(tv);

            if (isLibur) {
                liburBulanIni.append("• ").append(d).append(" — ")
                    .append(libur.get(key)).append("\n");
            }
        }

        calendarContainer.addView(grid);

        liburInfo.setText(liburBulanIni.length() == 0
            ? "Tidak ada libur nasional bulan ini"
            : liburBulanIni.toString().trim());

        TextView hint = new TextView(this);
        hint.setText("← geser untuk ganti bulan →");
        hint.setTextSize(11f);
        hint.setTextColor(Color.parseColor("#B0ABB8"));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 12, 0, 12);
        calendarContainer.addView(hint);
    }

    private String buildCountdown(String todayKey) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Date today;
        try {
            today = fmt.parse(todayKey);
        } catch (ParseException e) {
            return "";
        }
        if (today == null) return "";

        String nearestKey = null;
        Date nearest = null;
        long todayMs = today.getTime();
        for (Map.Entry<String, String> e : libur.entrySet()) {
            try {
                Date d = fmt.parse(e.getKey());
                if (d == null) continue;
                long diff = d.getTime() - todayMs;
                if (diff >= 0 && (nearest == null || diff < nearest.getTime() - todayMs)) {
                    nearest = d;
                    nearestKey = e.getKey();
                }
            } catch (ParseException ignored) {}
        }
        if (nearest == null) return "Tidak ada data libur mendatang";

        long days = (nearest.getTime() - todayMs) / (1000L * 60 * 60 * 24);
        SimpleDateFormat outFmt = new SimpleDateFormat("d MMMM yyyy", new Locale("id","ID"));
        if (days == 0) {
            return "Hari ini libur: " + libur.get(nearestKey);
        }
        return "Libur berikutnya: " + libur.get(nearestKey)
            + " (" + outFmt.format(nearest) + "), " + days + " hari lagi";
    }

    private View emptyCell() {
        View v = new View(this);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        v.setLayoutParams(lp);
        return v;
    }

    private void add(String date, String nama) { libur.put(date, nama); }

    private void seedLibur() {
        // 2026
        add("2026-01-01", "Tahun Baru 2026");
        add("2026-01-16", "Isra Mikraj");
        add("2026-02-17", "Tahun Baru Imlek");
        add("2026-03-18", "Cuti Bersama Nyepi");
        add("2026-03-19", "Nyepi");
        add("2026-03-20", "Idul Fitri");
        add("2026-03-21", "Idul Fitri");
        add("2026-03-23", "Cuti Bersama Idul Fitri");
        add("2026-03-24", "Cuti Bersama Idul Fitri");
        add("2026-03-25", "Cuti Bersama Idul Fitri");
        add("2026-04-03", "Wafat Isa Al-Masih");
        add("2026-04-05", "Paskah");
        add("2026-05-01", "Hari Buruh");
        add("2026-05-14", "Kenaikan Isa Al-Masih");
        add("2026-05-15", "Cuti Bersama Kenaikan");
        add("2026-05-27", "Idul Adha");
        add("2026-05-28", "Cuti Bersama Idul Adha");
        add("2026-06-01", "Hari Lahir Pancasila");
        add("2026-06-16", "Tahun Baru Islam");
        add("2026-08-17", "HUT Kemerdekaan RI");
        add("2026-08-25", "Maulid Nabi");
        add("2026-12-24", "Cuti Bersama Natal");
        add("2026-12-25", "Hari Raya Natal");
        add("2026-12-31", "Cuti Bersama Akhir Tahun");

        // 2027
        add("2027-01-01", "Tahun Baru 2027");
        add("2027-01-05", "Isra Mikraj");
        add("2027-02-06", "Tahun Baru Imlek");
        add("2027-03-08", "Cuti Bersama Nyepi");
        add("2027-03-09", "Nyepi");
        add("2027-03-10", "Idul Fitri");
        add("2027-03-11", "Idul Fitri");
        add("2027-03-12", "Cuti Bersama Idul Fitri");
        add("2027-03-26", "Wafat Isa Al-Masih");
        add("2027-03-28", "Paskah");
        add("2027-05-01", "Hari Buruh");
        add("2027-05-06", "Kenaikan Isa Al-Masih");
        add("2027-05-07", "Cuti Bersama Kenaikan");
        add("2027-05-17", "Idul Adha");
        add("2027-06-01", "Hari Lahir Pancasila");
        add("2027-06-06", "Tahun Baru Islam");
        add("2027-08-15", "Maulid Nabi");
        add("2027-08-17", "HUT Kemerdekaan RI");
        add("2027-12-24", "Cuti Bersama Natal");
        add("2027-12-25", "Hari Raya Natal");
        add("2027-12-31", "Cuti Bersama Akhir Tahun");

        // 2028
        add("2028-01-01", "Tahun Baru 2028");
        add("2028-01-26", "Tahun Baru Imlek");
        add("2028-02-18", "Isra Mikraj");
        add("2028-02-19", "Idul Fitri");
        add("2028-02-20", "Idul Fitri");
        add("2028-02-21", "Cuti Bersama Idul Fitri");
        add("2028-02-22", "Cuti Bersama Idul Fitri");
        add("2028-03-21", "Cuti Bersama Nyepi");
        add("2028-03-22", "Nyepi");
        add("2028-04-14", "Wafat Isa Al-Masih");
        add("2028-04-16", "Paskah");
        add("2028-05-01", "Hari Buruh");
        add("2028-05-25", "Kenaikan Isa Al-Masih");
        add("2028-05-26", "Cuti Bersama Kenaikan");
        add("2028-06-01", "Hari Lahir Pancasila");
        add("2028-06-04", "Tahun Baru Islam");
        add("2028-07-09", "Idul Adha");
        add("2028-08-03", "Maulid Nabi");
        add("2028-08-17", "HUT Kemerdekaan RI");
        add("2028-12-24", "Cuti Bersama Natal");
        add("2028-12-25", "Hari Raya Natal");
        add("2028-12-31", "Cuti Bersama Akhir Tahun");
    }
}
