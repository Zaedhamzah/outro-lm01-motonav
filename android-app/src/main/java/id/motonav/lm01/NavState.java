package id.motonav.lm01;

public class NavState {
    public enum Maneuver {
        UNKNOWN,
        STRAIGHT,
        SLIGHT_LEFT,
        SLIGHT_RIGHT,
        TURN_LEFT,
        TURN_RIGHT,
        SHARP_LEFT,
        SHARP_RIGHT,
        UTURN_LEFT,
        UTURN_RIGHT,
        ROUNDABOUT,
        KEEP_LEFT,
        KEEP_RIGHT,
        MERGE,
        EXIT,
        ARRIVED
    }

    public final Maneuver maneuver;
    public final int distanceMeters; // -1 if unknown
    public final String distanceLabel;
    public final String instruction;
    public final String street;
    public final String eta;
    public final String sourcePackage;
    public final long timestampMs;

    public NavState(
            Maneuver maneuver,
            int distanceMeters,
            String distanceLabel,
            String instruction,
            String street,
            String eta,
            String sourcePackage,
            long timestampMs
    ) {
        this.maneuver = maneuver == null ? Maneuver.UNKNOWN : maneuver;
        this.distanceMeters = distanceMeters;
        this.distanceLabel = distanceLabel == null ? "" : distanceLabel.trim();
        this.instruction = instruction == null ? "" : instruction.trim();
        this.street = street == null ? "" : street.trim();
        this.eta = eta == null ? "" : eta.trim();
        this.sourcePackage = sourcePackage == null ? "" : sourcePackage;
        this.timestampMs = timestampMs;
    }

    public boolean isValidNavigation() {
        return maneuver != Maneuver.UNKNOWN || distanceMeters >= 0 || !instruction.isEmpty();
    }

    public String signature() {
        return maneuver.name() + "|" + street.toLowerCase();
    }

    @Override
    public String toString() {
        return "NavState{maneuver=" + maneuver
                + ", dist=" + distanceMeters + "m (" + distanceLabel + ")"
                + ", street='" + street + "'"
                + ", eta='" + eta + "'"
                + ", src='" + sourcePackage + "'}";
    }
}
