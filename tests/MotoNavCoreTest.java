import id.motonav.lm01.BleFingerprinter;
import id.motonav.lm01.NavFormatter;
import id.motonav.lm01.NavParser;
import id.motonav.lm01.NavState;
import id.motonav.lm01.NavThrottler;

import java.util.Arrays;
import java.util.Collections;

public class MotoNavCoreTest {
    private static int passed = 0;

    private static void assertEq(String name, Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(name + " FAILED: expected=<" + expected + "> actual=<" + actual + ">");
        }
        passed++;
    }

    private static void assertTrue(String name, boolean cond) {
        if (!cond) {
            throw new AssertionError(name + " FAILED: condition was false");
        }
        passed++;
    }

    public static void main(String[] args) {
        // 1. Indonesian Google Maps parsing
        NavState s1 = NavParser.parse(
                "com.google.android.apps.maps",
                "200 m",
                "Belok kiri ke Jl. Jend. Sudirman",
                "12 mnt · 4,2 km",
                1000L
        );
        assertTrue("s1 not null", s1 != null);
        assertEq("s1 maneuver", NavState.Maneuver.TURN_LEFT, s1.maneuver);
        assertEq("s1 distance", 200, s1.distanceMeters);
        assertEq("s1 street", "Jl. Jend. Sudirman", s1.street);

        // 2. Comma decimal km parsing (Indonesian locale)
        NavState s2 = NavParser.parse(
                "com.google.android.apps.maps",
                "1,5 km",
                "Lurus terus di Jl. M.H. Thamrin",
                "14:25",
                2000L
        );
        assertEq("s2 maneuver", NavState.Maneuver.STRAIGHT, s2.maneuver);
        assertEq("s2 distance", 1500, s2.distanceMeters);

        // 3. Roundabout, U-turn, Sharp Right, Arrived
        assertEq("bundaran", NavState.Maneuver.ROUNDABOUT,
                NavParser.detectManeuver("di bundaran ambil keluar ke-2"));
        assertEq("putar balik", NavState.Maneuver.UTURN_RIGHT,
                NavParser.detectManeuver("putar balik menuju jl. gatot subroto"));
        assertEq("tajam kanan", NavState.Maneuver.SHARP_RIGHT,
                NavParser.detectManeuver("belok tajam ke kanan ke jl. asia afrika"));
        assertEq("sampai", NavState.Maneuver.ARRIVED,
                NavParser.detectManeuver("tujuan berada di sebelah kiri"));

        // 4. English Waze notification
        NavState sWaze = NavParser.parse(
                "com.waze",
                "50 m",
                "Turn right onto Jl. Braga",
                "5 min",
                3000L
        );
        assertEq("waze maneuver", NavState.Maneuver.TURN_RIGHT, sWaze.maneuver);
        assertEq("waze distance", 50, sWaze.distanceMeters);
        assertEq("waze street", "Jl. Braga", sWaze.street);

        // 5. Noise filter
        assertTrue("ignore offline map notif",
                NavParser.parse("com.google.android.apps.maps", "Peta offline", "Perbarui peta Jakarta", "", 4000L) == null);

        // 6. Formatter Unicode vs ASCII-safe
        NavFormatter.FormattedAlert unicodeAlert = NavFormatter.format(s1, false);
        assertTrue("unicode has arrow", unicodeAlert.title.contains("⬅"));
        assertTrue("unicode has 200m", unicodeAlert.title.contains("200m"));

        NavFormatter.FormattedAlert asciiAlert = NavFormatter.format(s1, true);
        assertTrue("ascii has <<", asciiAlert.title.contains("<<"));
        assertTrue("ascii no unicode arrow", !asciiAlert.title.contains("⬅"));

        NavFormatter.FormattedAlert urgentAlert = NavFormatter.format(sWaze, true);
        assertTrue("50m is urgent", urgentAlert.urgent);
        assertTrue("50m warns siap belok", urgentAlert.body.contains("SIAP BELOK"));

        // 7. Throttler checkpoints
        NavThrottler th = new NavThrottler(4000L);
        NavState t0 = new NavState(NavState.Maneuver.TURN_LEFT, 480, "480 m", "Belok kiri", "Jl. Sudirman", "", "maps", 10000L);
        NavState t1 = new NavState(NavState.Maneuver.TURN_LEFT, 420, "420 m", "Belok kiri", "Jl. Sudirman", "", "maps", 12000L);
        NavState t2 = new NavState(NavState.Maneuver.TURN_LEFT, 140, "140 m", "Belok kiri", "Jl. Sudirman", "", "maps", 16000L);
        NavState t3 = new NavState(NavState.Maneuver.TURN_RIGHT, 300, "300 m", "Belok kanan", "Jl. Thamrin", "", "maps", 17500L);
        assertTrue("t0 emit first", th.shouldEmit(t0, false));
        assertTrue("t1 throttled same bucket", !th.shouldEmit(t1, false));
        assertTrue("t2 emit closer checkpoint", th.shouldEmit(t2, false));
        assertTrue("t3 emit maneuver change immediately", th.shouldEmit(t3, false));

        // 8. BLE Fingerprinter
        assertTrue("fp dafit", BleFingerprinter.fingerprint(Collections.singletonList("0000feea-0000-1000-8000-00805f9b34fb")).contains("Da Fit"));
        assertTrue("fp nus", BleFingerprinter.fingerprint(Collections.singletonList("6e400001-b5a3-f393-e0a9-e50e24dcca9e")).contains("Nordic UART"));
        assertTrue("fp jieli", BleFingerprinter.fingerprint(Arrays.asList("00001800-0000-1000-8000-00805f9b34fb", "0000ae30-0000-1000-8000-00805f9b34fb")).contains("JieLi"));

        System.out.println("ALL " + passed + " JAVA CORE TESTS PASSED!");
    }
}
