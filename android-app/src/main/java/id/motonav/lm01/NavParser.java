package id.motonav.lm01;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses live Android navigation notifications from Google Maps, Waze, and OsmAnd
 * in both Indonesian and English into structured NavState objects.
 */
public class NavParser {
    public static final Set<String> SUPPORTED_PACKAGES = new HashSet<>(Arrays.asList(
            "com.google.android.apps.maps",
            "com.waze",
            "net.osmand",
            "net.osmand.plus",
            "com.here.app.maps"
    ));

    // Matches "200 m", "1,2 km", "1.5 km", "50m", "2 km"
    private static final Pattern DISTANCE_PATTERN = Pattern.compile(
            "(\\d+(?:[.,]\\d+)?)\\s*(km|m|meter|meters|kilometer|kilometers)\\b",
            Pattern.CASE_INSENSITIVE
    );

    // Matches ETA patterns like "14:25", "14.25", "12 mnt", "12 min", "1 jam 5 mnt"
    private static final Pattern ETA_PATTERN = Pattern.compile(
            "(\\d+\\s*(?:jam|hr|h)\\s*)?\\d+\\s*(?:mnt|menit|min|mins)|\\b\\d{1,2}[:.]\\d{2}\\b",
            Pattern.CASE_INSENSITIVE
    );

    public static boolean isSupportedPackage(String pkg) {
        return pkg != null && SUPPORTED_PACKAGES.contains(pkg);
    }

    public static NavState parse(String pkg, String title, String text, String subText, long nowMs) {
        String safeTitle = title == null ? "" : title.trim();
        String safeText = text == null ? "" : text.trim();
        String safeSub = subText == null ? "" : subText.trim();

        String combined = (safeTitle + " | " + safeText + " | " + safeSub).trim();
        if (combined.replace("|", "").trim().isEmpty()) {
            return null;
        }

        String lower = combined.toLowerCase(Locale.ROOT);

        // Ignore generic non-turn notifications (e.g. "Google Maps", "Review your trip", "Download offline maps")
        if (isNoiseNotification(lower)) {
            return null;
        }

        int distanceMeters = parseDistanceMeters(safeTitle);
        String distanceLabel = parseDistanceLabel(safeTitle);
        if (distanceMeters < 0) {
            distanceMeters = parseDistanceMeters(safeText);
            distanceLabel = parseDistanceLabel(safeText);
        }

        NavState.Maneuver maneuver = detectManeuver(lower);
        String street = extractStreet(safeTitle, safeText);
        String eta = extractEta(safeSub, safeText);

        // If arrived, distance is 0
        if (maneuver == NavState.Maneuver.ARRIVED && distanceMeters < 0) {
            distanceMeters = 0;
            distanceLabel = "0 m";
        }

        // Handle "sekarang" / "now" without explicit distance
        if (distanceMeters < 0 && (lower.contains("sekarang") || lower.contains(" now") || lower.startsWith("now "))) {
            distanceMeters = 0;
            distanceLabel = "SKRG";
        }

        String instruction = safeText.isEmpty() ? safeTitle : safeText;
        NavState state = new NavState(maneuver, distanceMeters, distanceLabel, instruction, street, eta, pkg, nowMs);
        return state.isValidNavigation() ? state : null;
    }

    private static boolean isNoiseNotification(String lower) {
        if (lower.contains("ulasan") || lower.contains("review your") || lower.contains("offline map")
                || lower.contains("peta offline") || lower.contains("bagikan lokasi")
                || lower.contains("location sharing") || lower.contains("kontribusi")
                || lower.contains("linimasa") || lower.contains("timeline")) {
            return true;
        }
        return false;
    }

    public static int parseDistanceMeters(String raw) {
        if (raw == null || raw.isEmpty()) return -1;
        Matcher m = DISTANCE_PATTERN.matcher(raw);
        if (!m.find()) return -1;
        String numStr = m.group(1).replace(',', '.');
        String unit = m.group(2).toLowerCase(Locale.ROOT);
        try {
            double val = Double.parseDouble(numStr);
            if (unit.startsWith("k")) {
                return (int) Math.round(val * 1000.0);
            }
            return (int) Math.round(val);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String parseDistanceLabel(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        Matcher m = DISTANCE_PATTERN.matcher(raw);
        if (!m.find()) return "";
        String num = m.group(1).replace(',', '.');
        String unit = m.group(2).toLowerCase(Locale.ROOT);
        if (unit.startsWith("k")) {
            return num + " km";
        }
        return num + " m";
    }

    public static NavState.Maneuver detectManeuver(String lower) {
        // Order matters: check specific phrases before generic "kiri"/"kanan"/"left"/"right"
        if (containsAny(lower, "tiba", "sampai di tujuan", "tujuan berada", "arrived", "destination is on", "reached your destination", "you have arrived")) {
            return NavState.Maneuver.ARRIVED;
        }
        if (containsAny(lower, "putar balik kiri", "u-turn left", "make a u-turn left")) {
            return NavState.Maneuver.UTURN_LEFT;
        }
        if (containsAny(lower, "putar balik kanan", "u-turn right", "make a u-turn right")) {
            return NavState.Maneuver.UTURN_RIGHT;
        }
        if (containsAny(lower, "putar balik", "balik arah", "putaran u", "u-turn", "uturn")) {
            return NavState.Maneuver.UTURN_RIGHT;
        }
        if (containsAny(lower, "bundaran", "roundabout", "traffic circle")) {
            return NavState.Maneuver.ROUNDABOUT;
        }
        if (containsAny(lower, "belok tajam ke kiri", "belok tajam kiri", "tajam kiri", "sharp left")) {
            return NavState.Maneuver.SHARP_LEFT;
        }
        if (containsAny(lower, "belok tajam ke kanan", "belok tajam kanan", "tajam kanan", "sharp right")) {
            return NavState.Maneuver.SHARP_RIGHT;
        }
        if (containsAny(lower, "agak ke kiri", "agak kiri", "serong kiri", "sedikit ke kiri", "slight left", "bear left")) {
            return NavState.Maneuver.SLIGHT_LEFT;
        }
        if (containsAny(lower, "agak ke kanan", "agak kanan", "serong kanan", "sedikit ke kanan", "slight right", "bear right")) {
            return NavState.Maneuver.SLIGHT_RIGHT;
        }
        if (containsAny(lower, "tetap di kiri", "ambil lajur kiri", "jalur kiri", "keep left")) {
            return NavState.Maneuver.KEEP_LEFT;
        }
        if (containsAny(lower, "tetap di kanan", "ambil lajur kanan", "jalur kanan", "keep right")) {
            return NavState.Maneuver.KEEP_RIGHT;
        }
        if (containsAny(lower, "belok kiri", "belok ke kiri", "turn left")) {
            return NavState.Maneuver.TURN_LEFT;
        }
        if (containsAny(lower, "belok kanan", "belok ke kanan", "turn right")) {
            return NavState.Maneuver.TURN_RIGHT;
        }
        if (containsAny(lower, "ambil jalan keluar", "keluar di", "take exit", "exit toward", "exit onto")) {
            return NavState.Maneuver.EXIT;
        }
        if (containsAny(lower, "bergabung", "merge")) {
            return NavState.Maneuver.MERGE;
        }
        if (containsAny(lower, "lurus", "terus", "lanjutkan", "menuju", "go straight", "continue", "head ")) {
            return NavState.Maneuver.STRAIGHT;
        }
        // Fallback single-word directional checks
        if (lower.contains("kiri") || lower.contains("left")) {
            return NavState.Maneuver.TURN_LEFT;
        }
        if (lower.contains("kanan") || lower.contains("right")) {
            return NavState.Maneuver.TURN_RIGHT;
        }
        return NavState.Maneuver.UNKNOWN;
    }

    private static String extractStreet(String title, String text) {
        String candidate = text.isEmpty() ? title : text;
        // Strip common leading verbs in Indonesian & English
        candidate = candidate.replaceFirst(
                "(?i)^(dalam\\s+\\d+(?:[.,]\\d+)?\\s*(?:km|m),?\\s*)?"
                        + "(belok\\s+(?:tajam\\s+|agak\\s+)?(?:ke\\s+)?(?:kiri|kanan)|"
                        + "putar\\s+balik(?:\\s+(?:kiri|kanan))?|"
                        + "lurus\\s+(?:terus)?|lanjutkan|tetap\\s+di\\s+(?:kiri|kanan)|"
                        + "turn\\s+(?:sharp\\s+|slight\\s+)?(?:left|right)|"
                        + "make\\s+a\\s+u-?turn|go\\s+straight|continue|keep\\s+(?:left|right))"
                        + "\\s*(?:ke|menuju|di|onto|toward|towards|on|at)?\\s*",
                ""
        ).trim();

        // Remove standalone distance prefixes like "200 m - "
        candidate = candidate.replaceFirst("(?i)^\\d+(?:[.,]\\d+)?\\s*(?:km|m)\\s*[·\\-–—:]?\\s*", "").trim();

        if (candidate.isEmpty()) {
            candidate = text.isEmpty() ? title : text;
        }
        // Keep street readable on the 240x296 popup
        if (candidate.length() > 42) {
            candidate = candidate.substring(0, 39).trim() + "...";
        }
        return candidate;
    }

    private static String extractEta(String subText, String text) {
        String source = (subText == null || subText.isEmpty()) ? "" : subText;
        if (!source.isEmpty() && source.length() <= 40) {
            return source;
        }
        Matcher m = ETA_PATTERN.matcher(source + " " + text);
        if (m.find()) {
            return m.group().trim();
        }
        return "";
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
