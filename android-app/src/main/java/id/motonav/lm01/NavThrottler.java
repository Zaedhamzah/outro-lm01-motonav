package id.motonav.lm01;

/**
 * Prevents flooding the Outro LM-01 with constant BLE vibration notifications.
 * Only emits when the maneuver/street changes or when distance crosses a key rider checkpoint.
 */
public class NavThrottler {
    private static final int[] CHECKPOINTS_METERS = {1000, 500, 300, 150, 50, 25, 0};

    private String lastSignature = "";
    private int lastBucket = Integer.MIN_VALUE;
    private long lastEmitMs = 0L;
    private final long minCooldownMs;

    public NavThrottler(long minCooldownMs) {
        this.minCooldownMs = minCooldownMs;
    }

    public boolean shouldEmit(NavState next, boolean force) {
        if (next == null || !next.isValidNavigation()) {
            return false;
        }
        if (force) {
            record(next);
            return true;
        }

        String sig = next.signature();
        int bucket = distanceBucket(next.distanceMeters);
        long elapsed = next.timestampMs - lastEmitMs;

        // First instruction ever
        if (lastEmitMs == 0L) {
            record(next);
            return true;
        }

        // Maneuver or street changed -> always notify immediately (1s anti-glitch guard)
        if (!sig.equals(lastSignature)) {
            if (elapsed >= 1000L) {
                record(next);
                return true;
            }
            return false;
        }

        // Arrived -> emit once
        if (next.maneuver == NavState.Maneuver.ARRIVED && lastBucket != 0) {
            record(next);
            return true;
        }

        // Same maneuver: emit when approaching closer checkpoint bucket
        if (bucket != lastBucket && bucket < lastBucket && elapsed >= minCooldownMs) {
            record(next);
            return true;
        }

        // Fallback periodic refresh if user is far away (>1000m) every 45s? No, keep watch quiet.
        return false;
    }

    public void reset() {
        lastSignature = "";
        lastBucket = Integer.MIN_VALUE;
        lastEmitMs = 0L;
    }

    private void record(NavState state) {
        lastSignature = state.signature();
        lastBucket = distanceBucket(state.distanceMeters);
        lastEmitMs = state.timestampMs;
    }

    public static int distanceBucket(int meters) {
        if (meters < 0) return -1;
        for (int cp : CHECKPOINTS_METERS) {
            if (meters >= cp) {
                if (cp == 1000) return 1000;
                return cp;
            }
        }
        return 0;
    }
}
