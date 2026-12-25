package id.motonav.lm01;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_NOTIF_PERM = 101;

    private MotoNavPrefs prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat logFmt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    private TextView tvStatusListener;
    private TextView tvStatusPostNotif;
    private TextView tvWatchClock;
    private TextView tvWatchSymbol;
    private TextView tvWatchDist;
    private TextView tvWatchTitle;
    private TextView tvWatchBody;
    private TextView tvLog;
    private Button btnDemo;

    private boolean demoRunning = false;
    private int demoIndex = 0;

    private final NavState[] demoRoute() {
        long t = System.currentTimeMillis();
        return new NavState[]{
                new NavState(NavState.Maneuver.STRAIGHT, 650, "650 m", "Lurus di Jl. M.H. Thamrin", "Jl. M.H. Thamrin", "14 mnt · 5,2 km", "DEMO", t),
                new NavState(NavState.Maneuver.TURN_LEFT, 200, "200 m", "Belok kiri ke Jl. Kebon Sirih", "Jl. Kebon Sirih", "12 mnt · 4,5 km", "DEMO", t + 1),
                new NavState(NavState.Maneuver.TURN_LEFT, 40, "40 m", "Belok kiri sekarang", "Jl. Kebon Sirih", "11 mnt · 4,3 km", "DEMO", t + 2),
                new NavState(NavState.Maneuver.ROUNDABOUT, 150, "150 m", "Di bundaran ambil keluar ke-2", "Bundaran HI", "9 mnt · 3,1 km", "DEMO", t + 3),
                new NavState(NavState.Maneuver.UTURN_RIGHT, 120, "120 m", "Putar balik di Jl. Sudirman", "Jl. Jend. Sudirman", "5 mnt · 1,6 km", "DEMO", t + 4),
                new NavState(NavState.Maneuver.ARRIVED, 0, "0 m", "Anda telah sampai di tujuan", "Plaza Senayan", "Tiba sekarang", "DEMO", t + 5)
        };
    }

    private final Runnable demoStep = new Runnable() {
        @Override
        public void run() {
            if (!demoRunning) return;
            NavState[] steps = demoRoute();
            if (demoIndex >= steps.length) {
                demoRunning = false;
                btnDemo.setText("▶ Simulasi Rute Motor");
                appendLog("Simulasi rute selesai.");
                return;
            }
            NavState s = steps[demoIndex++];
            boolean ok = MotoNavEmitter.emit(MainActivity.this, s, prefs.isFreshIdMode(), prefs.isAsciiSafe());
            if (!ok) {
                appendLog("Preview diperbarui (aktifkan izin notifikasi agar terkirim ke LM-01)");
            }
            handler.postDelayed(this, 3500L);
        }
    };

    private final BroadcastReceiver alertReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String symbol = intent.getStringExtra(MotoNavEmitter.EXTRA_SYMBOL);
            String dist = intent.getStringExtra(MotoNavEmitter.EXTRA_DIST);
            String title = intent.getStringExtra(MotoNavEmitter.EXTRA_TITLE);
            String body = intent.getStringExtra(MotoNavEmitter.EXTRA_BODY);
            boolean urgent = intent.getBooleanExtra(MotoNavEmitter.EXTRA_URGENT, false);
            String source = intent.getStringExtra(MotoNavEmitter.EXTRA_SOURCE);
            updateWatchPreview(symbol, dist, title, body, urgent);
            appendLog("[" + source + "] " + title);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new MotoNavPrefs(this);
        MotoNavEmitter.ensureChannel(this);

        tvStatusListener = findViewById(R.id.tvStatusListener);
        tvStatusPostNotif = findViewById(R.id.tvStatusPostNotif);
        tvWatchClock = findViewById(R.id.tvWatchClock);
        tvWatchSymbol = findViewById(R.id.tvWatchSymbol);
        tvWatchDist = findViewById(R.id.tvWatchDist);
        tvWatchTitle = findViewById(R.id.tvWatchTitle);
        tvWatchBody = findViewById(R.id.tvWatchBody);
        tvLog = findViewById(R.id.tvLog);
        btnDemo = findViewById(R.id.btnDemoRoute);

        Switch swEnabled = findViewById(R.id.swEnabled);
        Switch swAscii = findViewById(R.id.swAsciiSafe);
        Switch swFreshId = findViewById(R.id.swFreshId);
        Button btnAccess = findViewById(R.id.btnGrantAccess);
        Button btnPostPerm = findViewById(R.id.btnGrantPostNotif);
        Button btnTestSingle = findViewById(R.id.btnTestSingle);
        Button btnBleRecon = findViewById(R.id.btnBleRecon);
        Button btnClear = findViewById(R.id.btnClearNotif);

        swEnabled.setChecked(prefs.isEnabled());
        swAscii.setChecked(prefs.isAsciiSafe());
        swFreshId.setChecked(prefs.isFreshIdMode());

        swEnabled.setOnCheckedChangeListener((b, v) -> {
            prefs.setEnabled(v);
            appendLog(v ? "Mode Berkendara AKTIF" : "Mode Berkendara NONAKTIF");
        });
        swAscii.setOnCheckedChangeListener((b, v) -> {
            prefs.setAsciiSafe(v);
            appendLog(v ? "Format: ASCII Aman (anti-kotak di LM-01)" : "Format: Unicode Panah Besar");
        });
        swFreshId.setOnCheckedChangeListener((b, v) -> {
            prefs.setFreshIdMode(v);
            appendLog(v ? "ID Baru Aktif (paksa getar tiap belokan)" : "ID Tetap (update in-place)");
        });

        btnAccess.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            Toast.makeText(this, "Aktifkan 'MotoNav LM-01' lalu kembali ke sini", Toast.LENGTH_LONG).show();
        });

        btnPostPerm.setOnClickListener(v -> requestPostNotifPerm());

        btnTestSingle.setOnClickListener(v -> {
            NavState test = new NavState(
                    NavState.Maneuver.TURN_RIGHT, 150, "150 m",
                    "Belok kanan ke Jl. Sudirman", "Jl. Sudirman", "8 mnt · 2,4 km",
                    "TEST", System.currentTimeMillis()
            );
            MotoNavEmitter.emit(this, test, prefs.isFreshIdMode(), prefs.isAsciiSafe());
            Toast.makeText(this, "Test dikirim! Cek getaran Outro LM-01", Toast.LENGTH_SHORT).show();
        });

        btnDemo.setOnClickListener(v -> toggleDemo());
        btnBleRecon.setOnClickListener(v -> startActivity(new Intent(this, BleReconActivity.class)));
        btnClear.setOnClickListener(v -> {
            stopDemo();
            MotoNavEmitter.clearAll(this);
            appendLog("Semua notifikasi dibersihkan.");
        });

        updateWatchPreview(
                prefs.getLastSymbol(),
                prefs.getLastDist(),
                prefs.getLastTitle(),
                prefs.getLastBody(),
                false
        );
        appendLog("MotoNav LM-01 siap. Total kirim: " + prefs.getSentCount());
    }

    private void toggleDemo() {
        if (demoRunning) {
            stopDemo();
            return;
        }
        demoRunning = true;
        demoIndex = 0;
        btnDemo.setText("■ Stop Simulasi");
        appendLog("Memulai simulasi rute Jakarta (6 tahap)...");
        handler.post(demoStep);
    }

    private void stopDemo() {
        demoRunning = false;
        handler.removeCallbacks(demoStep);
        btnDemo.setText("▶ Simulasi Rute Motor");
    }

    private void updateWatchPreview(String symbol, String dist, String title, String body, boolean urgent) {
        tvWatchClock.setText(clockFmt.format(new Date()));
        tvWatchSymbol.setText(symbol == null ? "▲" : symbol);
        tvWatchSymbol.setTextColor(urgent ? Color.parseColor("#FFB020") : Color.parseColor("#22E58B"));
        tvWatchDist.setText(dist == null ? "--" : dist);
        tvWatchTitle.setText(title == null ? "" : title);
        tvWatchBody.setText(body == null ? "" : body);
    }

    private void appendLog(String msg) {
        String line = logFmt.format(new Date()) + "  " + msg;
        String current = tvLog.getText().toString();
        String[] lines = current.split("\n");
        StringBuilder sb = new StringBuilder(line);
        int maxKeep = Math.min(lines.length, 6);
        for (int i = 0; i < maxKeep; i++) {
            if (!lines[i].trim().isEmpty()) {
                sb.append("\n").append(lines[i]);
            }
        }
        tvLog.setText(sb.toString());
    }

    private void refreshPermissionBadges() {
        boolean listenerOk = isNotificationListenerEnabled();
        tvStatusListener.setText(listenerOk ? "Akses Notifikasi: AKTIF" : "Akses Notifikasi: BELUM");
        tvStatusListener.setTextColor(Color.parseColor(listenerOk ? "#22E58B" : "#FF6B6B"));

        boolean postOk = true;
        if (Build.VERSION.SDK_INT >= 33) {
            postOk = checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        }
        tvStatusPostNotif.setText(postOk ? "Izin Kirim Notif: OK" : "Izin Kirim Notif: BELUM");
        tvStatusPostNotif.setTextColor(Color.parseColor(postOk ? "#22E58B" : "#FFB020"));
    }

    private boolean isNotificationListenerEnabled() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (flat == null || flat.isEmpty()) return false;
        String myPkg = new ComponentName(this, NavListenerService.class).flattenToString();
        return flat.contains(myPkg);
    }

    private void requestPostNotifPerm() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIF_PERM);
        } else {
            Toast.makeText(this, "Android < 13 tidak butuh izin ini.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionBadges();
        tvWatchClock.setText(clockFmt.format(new Date()));
        IntentFilter filter = new IntentFilter(MotoNavEmitter.ACTION_ALERT_UPDATED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(alertReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(alertReceiver, filter);
        }
    }

    @Override
    protected void onPause() {
        try {
            unregisterReceiver(alertReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopDemo();
        super.onDestroy();
    }
}
