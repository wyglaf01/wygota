package com.wygtv.tv;

import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * The steampunk radio console (res/layout/activity_setup_radio.xml): a themed front panel for setup that
 * only calls the app's existing screens and dialogs. Opened from Settings &gt; Radio console; Back returns to Settings.
 *
 * Right column:  WygOTA Setup -> Settings (all groups)    Channel Scan -> HDHomeRun tuners (add / refresh channels after a scan)
 *                Location Settings -> Settings › Antenna   Font Size -> Subtitle text size (the app's only text-size setting)
 *                TV Guide Rows -> Live TV guide rows        Save Setup -> settings save as they change; offers a backup file
 * Bottom row:    Scan Channels -> as Channel Scan, Channel List -> Live TV, Settings -> Settings, Info -> About, Exit -> Quit
 * Dial:          OK opens the TV guide.
 */
final class RadioSetup {
    private RadioSetup() { }

    static final String MODE = "radio";
    private static final String[] NUMERALS = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};

    static void show(MainActivity a) {
        a.mode = MODE;
        a.screenGeneration++;
        final int generation = a.screenGeneration;
        LivePreview.release();
        LayoutInflater inflater = LayoutInflater.from(new ContextThemeWrapper(a, R.style.ThemeOverlay_WygOTA_Radio));
        View root = inflater.inflate(R.layout.activity_setup_radio, null);
        a.setContentView(root);

        // ---- right column: existing Settings code paths
        menu(a, root, R.id.radio_btn_setup, 0, () -> Menus.settings(a));
        menu(a, root, R.id.radio_btn_scan, 1, () -> scan(a));
        menu(a, root, R.id.radio_btn_location, 2, () -> Menus.settingsGroup(a, Menus.GROUP_PLAYLISTS));
        menu(a, root, R.id.radio_btn_font, 3, () -> fontSize(a));
        menu(a, root, R.id.radio_btn_rows, 4, () -> guideRows(a));
        menu(a, root, R.id.radio_btn_save, 5, () -> save(a));

        // ---- bottom knobs and toggle
        control(root, R.id.radio_ctl_scan, () -> scan(a));
        control(root, R.id.radio_ctl_channels, () -> a.browse("live"));
        control(root, R.id.radio_ctl_settings, () -> Menus.settings(a));
        control(root, R.id.radio_ctl_info, () -> Menus.about(a));
        control(root, R.id.radio_ctl_exit, a::confirmExit);

        // ---- dial
        View dial = root.findViewById(R.id.radio_dial);
        dial.setOnClickListener(v -> a.openGuide(null));
        dial.setOnFocusChangeListener((v, f) -> { lift(v, f, 1.04f); if (f) turnDial(root, 0); });
        FrameLayout numerals = root.findViewById(R.id.radio_dial_numerals);
        numerals.post(() -> placeNumerals(a, numerals));

        fillNowPlaying(a, root, generation);
        root.findViewById(R.id.radio_btn_setup).requestFocus();
    }

    /** Back on the console goes to Settings, where it was opened. */
    static boolean back(MainActivity a) {
        if (!MODE.equals(a.mode)) return false;
        Menus.settings(a);
        return true;
    }

    // ------------------------------------------------------------------ actions (existing code paths)

    /** Same as Settings › Antenna › HDHomeRun antenna TV: add a tuner, or pick one to refresh its channels after a scan. */
    private static void scan(MainActivity a) {
        if (Menus.hdhrTuners(a).isEmpty()) Menus.hdhrForm(a, null); else Menus.tunerList(a);
    }

    /** The app's existing text-size setting (Settings › Manage player › Subtitle text size). */
    private static void fontSize(MainActivity a) {
        new Dialogs.Builder(a).setTitle("Subtitle text size")
                .setSingleChoiceItems(SubSources.SIZE_LABELS, SubSources.sizeIndex(a.prefs), (d, i) -> {
                    d.dismiss();
                    a.prefs.edit().putString(SubSources.PREF_SIZE, SubSources.SIZE_KEYS[i]).apply();
                    Toast.makeText(a, "Text size: " + SubSources.SIZE_LABELS[i], Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Cancel", null).show();
    }

    /** Settings › Appearance › Live TV guide rows (same pref and choices). */
    private static void guideRows(MainActivity a) {
        final String[] keys = {"3", "4", "5"};
        new Dialogs.Builder(a).setTitle("Channel rows in the Live TV guide")
                .setSingleChoiceItems(new String[]{"3 rows", "4 rows", "5 rows"}, Menus.indexOf(keys, String.valueOf(a.prefs.getInt("guide_rows", 4))), (d, i) -> {
                    d.dismiss();
                    a.prefs.edit().putInt("guide_rows", 3 + i).apply();
                    Toast.makeText(a, "TV guide rows: " + (3 + i), Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Cancel", null).show();
    }

    /** Settings save as soon as they change; Save Setup confirms that and offers the existing backup file. */
    private static void save(MainActivity a) {
        new Dialogs.Builder(a).setTitle("Setup saved")
                .setMessage("Your tuner, guide and display settings are saved on this TV as you change them.\n\nAlso save a backup file to Downloads?")
                .setPositiveButton("Back up", (d, w) -> Backup.backup(a))
                .setNegativeButton("Done", null).show();
    }

    // ------------------------------------------------------------------ wiring helpers

    private static void menu(MainActivity a, View root, int id, int hour, Runnable r) {
        View v = root.findViewById(id);
        v.setOnClickListener(w -> r.run());
        v.setOnFocusChangeListener((w, f) -> { lift(w, f, 1.05f); if (f) turnDial(root, hour * 2 + 1); });
    }

    private static void control(View root, int id, Runnable r) {
        View v = root.findViewById(id);
        v.setOnClickListener(w -> r.run());
        v.setOnFocusChangeListener((w, f) -> lift(w, f, 1.08f));
    }

    private static void lift(View v, boolean focused, float scale) {
        v.animate().scaleX(focused ? scale : 1f).scaleY(focused ? scale : 1f).setDuration(120).start();
    }

    /** Swings the dial pointer to a Roman numeral (0 = XII) as focus moves down the menu. */
    private static void turnDial(View root, int numeral) {
        View p = root.findViewById(R.id.radio_dial_pointer);
        if (p != null) p.animate().rotation(numeral * 30f).setDuration(350).setInterpolator(new DecelerateInterpolator()).start();
    }

    private static void placeNumerals(MainActivity a, FrameLayout box) {
        int size = Math.min(box.getWidth(), box.getHeight());
        if (size <= 0) return;
        float r = size * 0.25f, c = size / 2f;
        for (int i = 0; i < 12; i++) {
            TextView t = new TextView(box.getContext(), null, 0, R.style.Widget_WygOTA_Radio_Crt);
            t.setText(NUMERALS[i]);
            t.setTextSize(i % 3 == 0 ? 15 : 12);
            t.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD);
            t.setGravity(Gravity.CENTER);
            int w = a.dp(34), h = a.dp(22);
            double ang = Math.toRadians(i * 30 - 90);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h);
            lp.leftMargin = Math.round(c + (float) (r * Math.cos(ang)) - w / 2f);
            lp.topMargin = Math.round(c + (float) (r * Math.sin(ang)) - h / 2f);
            box.addView(t, lp);
        }
    }

    // ------------------------------------------------------------------ NOW PLAYING + gauges

    private static void fillNowPlaying(MainActivity a, View root, int generation) {
        TextView channel = root.findViewById(R.id.radio_np_channel), title = root.findViewById(R.id.radio_np_title),
                desc = root.findViewById(R.id.radio_np_desc), time = root.findViewById(R.id.radio_np_time);
        JSONObject last = null;
        JSONArray recent = a.library.recent();
        for (int i = 0; i < recent.length(); i++) {
            JSONObject o = recent.optJSONObject(i);
            if (o != null && "live".equals(o.optString("type"))) { last = o; break; }
        }
        List<JSONObject> tuners = Menus.hdhrTuners(a);
        if (last != null) {
            channel.setText(last.optString("title", "Last channel"));
            title.setText("Last watched  •  " + android.text.format.DateUtils.getRelativeTimeSpanString(last.optLong("at", System.currentTimeMillis())));
            desc.setText("Press OK on the dial for the TV guide, or Channel List to tune in.");
        } else {
            channel.setText("CH  --.-");
            title.setText(tuners.isEmpty() ? "No tuner set up yet" : "Nothing watched yet");
            desc.setText(tuners.isEmpty() ? "Choose Channel Scan to find your HDHomeRun tuner and load its channels." : "Open Channel List or the TV guide to start watching antenna TV.");
        }
        java.text.DateFormat clock = android.text.format.DateFormat.getTimeFormat(a);
        time.setText(clock.format(new java.util.Date()) + "   " + Brand.NAME + " " + Updater.installedName(a));

        TextView tunerLabel = root.findViewById(R.id.radio_gauge_tuner_label);
        tunerLabel.setText(tuners.isEmpty() ? "No tuner" : tuners.size() == 1 ? "1 tuner" : tuners.size() + " tuners");
        needle(root, R.id.radio_gauge_tuner_needle, tuners.isEmpty() ? 0 : 60);
        signal(root, -1);
        if (tuners.isEmpty()) return;

        // Live signal from the HDHomeRun's own status page (only reported for tuners in use).
        final String base = Hdhr.baseOfLineup(tuners.get(0).optString("url"));
        if (base.isEmpty()) return;
        new Thread(() -> {
            int strength = -1, quality = -1, busy = 0, total = 0;
            try {
                JSONArray st = new JSONArray(Library.download(base + "/status.json", 3000));
                for (int i = 0; i < st.length(); i++) {
                    JSONObject t = st.optJSONObject(i);
                    if (t == null || !t.optString("Resource").startsWith("tuner")) continue;
                    total++;
                    if (t.has("SignalStrengthPercent")) { busy++; strength = Math.max(strength, t.optInt("SignalStrengthPercent")); quality = Math.max(quality, t.optInt("SignalQualityPercent", -1)); }
                }
            } catch (Exception ignored) { }
            final int s = strength, q = quality, b = busy, n = total;
            a.runOnUiThread(() -> {
                if (a.screenGeneration != generation || !MODE.equals(a.mode)) return;
                signal(root, s);
                if (n > 0) {
                    tunerLabel.setText(b + " of " + n + " busy");
                    needle(root, R.id.radio_gauge_tuner_needle, 100f * b / n);
                }
                if (q >= 0) ((TextView) root.findViewById(R.id.radio_np_title)).append("  •  quality " + q + "%");
            });
        }).start();
    }

    /** Signal strength 0..100 on the VU gauge and CRT bar; -1 = no reading (no tuner in use). */
    private static void signal(View root, int percent) {
        ProgressBar bar = root.findViewById(R.id.radio_np_signal);
        TextView value = root.findViewById(R.id.radio_np_signal_value);
        bar.setProgress(Math.max(0, percent));
        value.setText(percent < 0 ? "idle" : percent + "%");
        needle(root, R.id.radio_gauge_signal_needle, Math.max(0, percent));
    }

    /** Gauge needle: 0% at -90°, 100% at +90° (the meters' arc). */
    private static void needle(View root, int id, float percent) {
        root.findViewById(id).animate().rotation(-90f + 1.8f * Math.max(0, Math.min(100, percent))).setDuration(600).start();
    }
}
