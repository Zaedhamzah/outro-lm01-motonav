package id.motonav.lm01;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

/**
 * Listens for live navigation notifications from Google Maps, Waze, and OsmAnd,
 * parses turn instructions, throttles duplicates, and re-emits ultra-short alerts
 * for the Outro LM-01 smartwatch.
 */
public class NavListenerService extends NotificationListenerService {
    private static final String TAG = "MotoNavListener";
    private final NavThrottler throttler = new NavThrottler(4000L);

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        Log.i(TAG, "MotoNav NotificationListener connected");
        MotoNavEmitter.ensureChannel(this);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String pkg = sbn.getPackageName();
        if (pkg == null || pkg.equals(getPackageName())) {
            return; // Ignore our own re-emitted notifications to prevent loops
        }

        MotoNavPrefs prefs = new MotoNavPrefs(this);
        if (!prefs.isEnabled()) return;

        if (!NavParser.isSupportedPackage(pkg) && !prefs.isDebugAllApps()) {
            return;
        }

        Notification notif = sbn.getNotification();
        if (notif == null || notif.extras == null) return;

        Bundle extras = notif.extras;
        String title = charSeqToString(extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = charSeqToString(extras.getCharSequence(Notification.EXTRA_TEXT));
        String bigText = charSeqToString(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
        String subText = charSeqToString(extras.getCharSequence(Notification.EXTRA_SUB_TEXT));

        String bestText = !bigText.isEmpty() ? bigText : text;

        NavState state = NavParser.parse(pkg, title, bestText, subText, System.currentTimeMillis());
        if (state == null) return;

        if (throttler.shouldEmit(state, false)) {
            Log.i(TAG, "Emitting to LM-01: " + state);
            MotoNavEmitter.emit(this, state, prefs.isFreshIdMode(), prefs.isAsciiSafe());
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null && NavParser.isSupportedPackage(sbn.getPackageName())) {
            throttler.reset();
        }
    }

    private static String charSeqToString(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
