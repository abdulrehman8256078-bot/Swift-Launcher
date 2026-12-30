package com.swift.launcher;
import android.media.session.MediaController;

import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity implements LocationListener {
    private static final String[] NAMES = {"Crimson Red","Ice Blue","Emerald Green","Amber Gold","Violet","Cyan","Pure Silver"};
    private static final int[] COLORS = {0xFFE0243A,0xFF8FD3FF,0xFF22C783,0xFFFFB300,0xFF9B6CFF,0xFF00E5FF,0xFFD5D8DC};
    private static final long START = SystemClock.elapsedRealtime();
    private static float meters;
    private final Handler handler = new Handler();
    private SharedPreferences prefs;
    private int accent;
    private TextView clock, drive, date, speed, track, artist, play;
    private ImageView car, art;
    private Location last;
    private long lastFix;
    private boolean dim;

    private final Runnable tick = new Runnable() {
        public void run() {
            Date now = new Date();
            clock.setText(new SimpleDateFormat("HH:mm", Locale.US).format(now));
            date.setText(new SimpleDateFormat("EEE d MMM", Locale.US).format(now));
            drive.setText(String.format(Locale.US, "%d min\n%.1f km",
                    (SystemClock.elapsedRealtime() - START) / 60000, meters / 1000));
            if (SystemClock.elapsedRealtime() - lastFix > 5000) speed.setText("--");
            updateMedia();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("s", MODE_PRIVATE);
        accent = COLORS[prefs.getInt("theme", 0)];

        LinearLayout root = box(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(0xFF0A0A0C);

        LinearLayout rail = box(LinearLayout.VERTICAL);
        clock = text("", 30, Color.WHITE);
        add(rail, clock, 1);
        add(rail, button("➤\nNavigation", v -> navigate()), 1.4f);
        add(rail, button("♫\nMusic", v -> open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))), 1.4f);
        add(rail, button("✆\nPhone", v -> open(new Intent(Intent.ACTION_DIAL))), 1.4f);
        add(rail, button("▦\nApps", v -> showApps()), 1.4f);
        add(rail, button("☀ Dim", v -> toggleDim()), 0.8f);
        add(rail, button("⚙ Set", v -> settings()), 0.8f);
        add(rail, button("● Voice", v -> open(new Intent(Intent.ACTION_VOICE_COMMAND))), 0.8f);
        add(root, rail, 10);

        LinearLayout center = box(LinearLayout.VERTICAL);
        add(center, text("SUZUKI SWIFT 1.3 DLX", 18, accent), 0.5f);
        add(center, text(prefs.getString("title", "SWIFT"), 46, Color.WHITE), 1);
        car = new ImageView(this);
        car.setContentDescription("Car");
        add(center, car, 4);
        LinearLayout tiles = box(LinearLayout.HORIZONTAL);
        drive = tile(tiles, "DRIVE TIME");
        date = tile(tiles, "DATE");
        speed = tile(tiles, "GPS KM/H");
        add(center, tiles, 2);
        add(root, center, 58);

        LinearLayout right = box(LinearLayout.VERTICAL);
        add(right, button("➤\nTap to open Navigation /\nAndroid Auto", v -> navigate()), 55);
        LinearLayout media = box(LinearLayout.VERTICAL);
        media.setBackground(card());
        art = new ImageView(this);
        add(media, art, 3);
        track = text("", 20, Color.WHITE);
        track.setSingleLine();
        track.setOnClickListener(v -> {
            if (controller() == null) open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        });
        artist = text("", 16, Color.GRAY);
        artist.setSingleLine();
        add(media, track, 1);
        add(media, artist, 1);
        LinearLayout keys = box(LinearLayout.HORIZONTAL);
        add(keys, button("◀◀", v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)), 1);
        play = button("▶ ❚❚", v -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        add(keys, play, 1);
        add(keys, button("▶▶", v -> media(KeyEvent.KEYCODE_MEDIA_NEXT)), 1);
        add(media, keys, 2);
        add(right, media, 45);
        add(root, right, 32);
        setContentView(root);
    }

    private LinearLayout box(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }
    private void add(LinearLayout parent, View v, float weight) {
        boolean vertical = parent.getOrientation() == LinearLayout.VERTICAL;
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(vertical ? -1 : 0, vertical ? 0 : -1, weight);
        p.setMargins(3, 3, 3, 3);
        parent.addView(v, p);
    }
    private TextView text(String s, int px, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(0, px);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }
    private GradientDrawable card() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF17171C);
        g.setCornerRadius(14);
        g.setStroke(1, accent & 0x66FFFFFF);
        return g;
    }
    private TextView button(String s, View.OnClickListener l) {
        TextView t = text(s, 17, accent);
        t.setBackground(card());
        t.setOnClickListener(l);
        return t;
    }
    private TextView tile(LinearLayout row, String label) {
        LinearLayout l = box(LinearLayout.VERTICAL);
        l.setBackground(card());
        add(l, text(label, 14, accent), 1);
        TextView value = text("--", 26, Color.WHITE);
        add(l, value, 2);
        add(row, l, 1);
        return value;
    }

    private void open(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "Not available on this unit", Toast.LENGTH_SHORT).show(); }
    }
    private void navigate() {
        for (String p : new String[]{"com.andrerinas.headunitrevived", "com.zjinnova.zlink", "com.google.android.apps.maps"}) {
            Intent i = getPackageManager().getLaunchIntentForPackage(p);
            if (i != null) { open(i); return; }
        }
        open(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0")));
    }
    private void showApps() {
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        final List<ResolveInfo> apps = getPackageManager().queryIntentActivities(q, 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(getPackageManager()));
        List<String> labels = new ArrayList<>();
        for (ResolveInfo r : apps) labels.add(r.loadLabel(getPackageManager()).toString());
        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        final Dialog d = new AlertDialog.Builder(this).setTitle("Apps").setView(grid).show();
        grid.setOnItemClickListener((a, v, pos, id) -> {
            android.content.pm.ActivityInfo info = apps.get(pos).activityInfo;
            d.dismiss();
            open(new Intent().setClassName(info.packageName, info.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        });
    }
    private void toggleDim() {
        dim = !dim;
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.screenBrightness = dim ? 0.1f : -1f;
        getWindow().setAttributes(p);
    }
    private void settings() {
        new AlertDialog.Builder(this).setTitle("Settings")
            .setItems(new String[]{"Accent colour", "Model title"}, (d, which) -> {
                if (which == 0) {
                    new AlertDialog.Builder(this).setItems(NAMES, (x, n) -> {
                        prefs.edit().putInt("theme", n).apply();
                        recreate();
                    }).show();
                } else {
                    final EditText input = new EditText(this);
                    input.setSingleLine();
                    input.setText(prefs.getString("title", "SWIFT"));
                    new AlertDialog.Builder(this).setView(input).setPositiveButton("Save", (x, n) -> {
                        prefs.edit().putString("title", input.getText().toString()).apply();
                        recreate();
                    }).show();
                }
            }).show();
    }

    private MediaController controller() {
        try {
            MediaSessionManager m = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
            List<MediaController> l = m.getActiveSessions(new ComponentName(this, MediaListener.class));
            return l.isEmpty() ? null : l.get(0);
        } catch (SecurityException e) { return null; }
    }
    private void updateMedia() {
        MediaController c = controller();
        MediaMetadata m = c == null ? null : c.getMetadata();
        track.setText(m == null ? "Tap to enable media info" : m.getString(MediaMetadata.METADATA_KEY_TITLE));
        artist.setText(m == null ? "" : m.getString(MediaMetadata.METADATA_KEY_ARTIST));
        art.setImageBitmap(m == null ? null : m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART));
    }
    private void media(int key) {
        MediaController c = controller();
        KeyEvent down = new KeyEvent(KeyEvent.ACTION_DOWN, key), up = new KeyEvent(KeyEvent.ACTION_UP, key);
        if (c != null) {
            c.dispatchMediaButtonEvent(down);
            c.dispatchMediaButtonEvent(up);
        } else {
            AudioManager a = (AudioManager) getSystemService(AUDIO_SERVICE);
            a.dispatchMediaKeyEvent(down);
            a.dispatchMediaKeyEvent(up);
        }
    }

    private void loadCar() {
        File f = new File(Environment.getExternalStorageDirectory(), "car.png");
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        o.inSampleSize = Math.max(1, o.outWidth / 600);
        o.inJustDecodeBounds = false;
        car.setImageBitmap(BitmapFactory.decodeFile(f.getPath(), o));
    }

    @Override protected void onResume() {
        super.onResume();
        loadCar();
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm.getAllProviders().contains(LocationManager.GPS_PROVIDER))
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
        handler.post(tick);
    }
    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }
    @Override protected void onDestroy() {
        ((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(this);
        super.onDestroy();
    }
    @Override public void onLocationChanged(Location l) {
        // GPS stays registered while other apps are in front, so trip distance keeps counting.
        if (last != null && l.getSpeed() > 1) meters += last.distanceTo(l);
        last = l;
        lastFix = SystemClock.elapsedRealtime();
        speed.setText(String.valueOf(Math.round(l.getSpeed() * 3.6f)));
    }
    @Override public void onStatusChanged(String p, int s, Bundle b) {}
    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) {}
    @Override public void onBackPressed() {}
}
