package id.motonav.lm01;

/**
 * Formats NavState into ultra-legible short text tailored for the Outro LM-01
 * 2.01" (240x296) TFT notification popup. Supports both Unicode arrows and ASCII-safe
 * fallback for cheap JL/Bluetrum smartwatch firmware that draws missing glyphs as boxes.
 */
public class NavFormatter {
    public static class FormattedAlert {
        public final String title;
        public final String body;
        public final String bigSymbol;
        public final String shortLabel;
        public final boolean urgent;

        public FormattedAlert(String title, String body, String bigSymbol, String shortLabel, boolean urgent) {
            this.title = title;
            this.body = body;
            this.bigSymbol = bigSymbol;
            this.shortLabel = shortLabel;
            this.urgent = urgent;
        }
    }

    public static FormattedAlert format(NavState state, boolean asciiSafe) {
        String symbol = asciiSafe ? asciiSymbol(state.maneuver) : unicodeSymbol(state.maneuver);
        String label = shortIndonesianLabel(state.maneuver);
        String dist = formatDistanceShort(state.distanceMeters, state.distanceLabel);
        boolean urgent = (state.distanceMeters >= 0 && state.distanceMeters <= 100)
                || state.maneuver == NavState.Maneuver.ARRIVED
                || state.maneuver == NavState.Maneuver.SHARP_LEFT
                || state.maneuver == NavState.Maneuver.SHARP_RIGHT
                || state.maneuver == NavState.Maneuver.UTURN_LEFT
                || state.maneuver == NavState.Maneuver.UTURN_RIGHT;

        String title;
        if (state.maneuver == NavState.Maneuver.ARRIVED) {
            title = symbol + " SAMPAI TUJUAN";
        } else if (!dist.isEmpty()) {
            title = symbol + " " + dist + " - " + label;
        } else {
            title = symbol + " " + label;
        }

        StringBuilder body = new StringBuilder();
        if (!state.street.isEmpty()) {
            body.append(state.street);
        } else if (!state.instruction.isEmpty()) {
            body.append(state.instruction);
        }

        if (!state.eta.isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append("ETA: ").append(state.eta);
        }

        if (urgent && state.maneuver != NavState.Maneuver.ARRIVED && state.distanceMeters >= 0 && state.distanceMeters <= 50) {
            if (body.length() > 0) body.append("\n");
            body.append("[SIAP BELOK!]");
        }

        return new FormattedAlert(title, body.toString(), symbol, label, urgent);
    }

    public static String unicodeSymbol(NavState.Maneuver m) {
        switch (m) {
            case STRAIGHT: return "⬆";
            case SLIGHT_LEFT: return "↖";
            case SLIGHT_RIGHT: return "↗";
            case TURN_LEFT: return "⬅";
            case TURN_RIGHT: return "➡";
            case SHARP_LEFT: return "↙";
            case SHARP_RIGHT: return "↘";
            case UTURN_LEFT: return "↺";
            case UTURN_RIGHT: return "↻";
            case ROUNDABOUT: return "⟳";
            case KEEP_LEFT: return "↖";
            case KEEP_RIGHT: return "↗";
            case MERGE: return "↑";
            case EXIT: return "↗";
            case ARRIVED: return "★";
            default: return "▲";
        }
    }

    public static String asciiSymbol(NavState.Maneuver m) {
        switch (m) {
            case STRAIGHT: return "^";
            case SLIGHT_LEFT: return "<^";
            case SLIGHT_RIGHT: return "^>";
            case TURN_LEFT: return "<<";
            case TURN_RIGHT: return ">>";
            case SHARP_LEFT: return "<<<";
            case SHARP_RIGHT: return ">>>";
            case UTURN_LEFT: return "U<";
            case UTURN_RIGHT: return "U>";
            case ROUNDABOUT: return "(O)";
            case KEEP_LEFT: return "|<";
            case KEEP_RIGHT: return ">|";
            case MERGE: return "Y";
            case EXIT: return "EXIT";
            case ARRIVED: return "[OK]";
            default: return "->";
        }
    }

    public static String shortIndonesianLabel(NavState.Maneuver m) {
        switch (m) {
            case STRAIGHT: return "LURUS";
            case SLIGHT_LEFT: return "SERONG KIRI";
            case SLIGHT_RIGHT: return "SERONG KANAN";
            case TURN_LEFT: return "KIRI";
            case TURN_RIGHT: return "KANAN";
            case SHARP_LEFT: return "TAJAM KIRI";
            case SHARP_RIGHT: return "TAJAM KANAN";
            case UTURN_LEFT:
            case UTURN_RIGHT: return "PUTAR BALIK";
            case ROUNDABOUT: return "BUNDARAN";
            case KEEP_LEFT: return "LAJUR KIRI";
            case KEEP_RIGHT: return "LAJUR KANAN";
            case MERGE: return "GABUNG";
            case EXIT: return "KELUAR";
            case ARRIVED: return "SAMPAI";
            default: return "NAVIGASI";
        }
    }

    public static String formatDistanceShort(int meters, String fallback) {
        if (meters == 0) return "SKRG";
        if (meters > 0 && meters < 1000) return meters + "m";
        if (meters >= 1000) {
            double km = meters / 1000.0;
            if (km >= 10.0) {
                return Math.round(km) + "km";
            }
            return String.format(java.util.Locale.US, "%.1fkm", km);
        }
        return fallback == null ? "" : fallback;
    }
}
