package id.motonav.lm01;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Emits ultra-clean high-priority notifications designed to be picked up by the
 * Outro LM-01 companion app (Da Fit, FitCloudPro, GloryFit, RDFit, VeryFit, etc.).
 */
public class MotoNavEmitter {
    public static final String CHANNEL_ID = "motonav_lm01_turn";
    public static final String ACTION_ALERT_UPDATED = "id.motonav.lm01.ALERT_UPDATED";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_BODY = "body";
    public static final String EXTRA_SYMBOL = "symbol";
    public static final String EXTRA_DIST = "dist";
    public static final String EXTRA_URGENT = "urgent";
    public static final String EXTRA_SOURCE = "source";

    private static final int FIXED_NOTIF_ID = 9001;
    private static final AtomicInteger ROLLING_ID = new AtomicInteger(9100);
    private static int lastNotifId = FIXED_NOTIF_ID;

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel existing = nm.getNotificationChannel(CHANNEL_ID);
            if (existing != null) return;

            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "MotoNav LM-01 Turn Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            ch.setDescription("Notifikasi arah belok untuk dikirim ke smartwatch Outro LM-01");
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 120, 80, 120});
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
    }

    public static boolean emit(Context context, NavState state, boolean freshId, boolean asciiSafe) {
        ensureChannel(context);
        NavFormatter.FormattedAlert alert = NavFormatter.format(state, asciiSafe);
        String distText = NavFormatter.formatDistanceShort(state.distanceMeters, state.distanceLabel);

        MotoNavPrefs prefs = new MotoNavPrefs(context);
        prefs.saveLastAlert(alert.bigSymbol, distText.isEmpty() ? "--" : distText, alert.title, alert.body);

        // Broadcast to UI if open
        Intent uiIntent = new Intent(ACTION_ALERT_UPDATED);
        uiIntent.setPackage(context.getPackageName());
        uiIntent.putExtra(EXTRA_TITLE, alert.title);
        uiIntent.putExtra(EXTRA_BODY, alert.body);
        uiIntent.putExtra(EXTRA_SYMBOL, alert.bigSymbol);
        uiIntent.putExtra(EXTRA_DIST, distText.isEmpty() ? "--" : distText);
        uiIntent.putExtra(EXTRA_URGENT, alert.urgent);
        uiIntent.putExtra(EXTRA_SOURCE, state.sourcePackage);
        context.sendBroadcast(uiIntent);

        if (Build.VERSION.SDK_INT >= 33) {
            if (context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return false;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(context, 0, openIntent, piFlags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);

        builder.setSmallIcon(R.drawable.ic_motonav)
                .setContentTitle(alert.title)
                .setContentText(alert.body.replace("\n", " | "))
                .setStyle(new Notification.BigTextStyle().bigText(alert.body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVisibility(Notification.VISIBILITY_PUBLIC);

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setPriority(Notification.PRIORITY_HIGH);
        }

        int newId;
        if (freshId) {
            // Cancel old popup so companion app reliably triggers BLE vibration for the new turn
            nm.cancel(lastNotifId);
            int next = ROLLING_ID.incrementAndGet();
            if (next > 9999) {
                ROLLING_ID.set(9100);
                next = 9101;
            }
            newId = next;
        } else {
            newId = FIXED_NOTIF_ID;
        }

        lastNotifId = newId;
        nm.notify(newId, builder.build());
        return true;
    }

    public static void clearAll(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancelAll();
        }
    }
}
