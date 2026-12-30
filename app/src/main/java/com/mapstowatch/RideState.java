package com.mapstowatch;

/** The current step and trip, for the app's screen. Written by the notification service and read by the screen. */
final class RideState {
    /** A distance that grows by more than this belongs to a new step with the same words. */
    private static final int NEW_STEP_JUMP_METERS = 150;

    private NavInstruction step;
    private TripInfo trip;
    private String passedRoad = "";
    private int stepStartMeters;
    private int tripStartMeters;

    /** What the screen needs, copied at one moment. */
    record Snapshot(NavInstruction step, TripInfo trip, String passedRoad, double closeness, double progress) {}

    synchronized void update(NavInstruction next, TripInfo nextTrip) {
        boolean isNewRoad = step != null && !step.instruction.equals(next.instruction);
        if (isNewRoad) passedRoad = step.road();
        if (step == null || isNewRoad || next.meters - step.meters > NEW_STEP_JUMP_METERS) stepStartMeters = next.meters;
        if (step == null) tripStartMeters = 0;
        tripStartMeters = Math.max(tripStartMeters, nextTrip.metersLeft);
        step = next;
        trip = nextTrip;
    }

    synchronized void clear() {
        step = null;
        trip = null;
        passedRoad = "";
    }

    /** Null when not navigating. */
    synchronized Snapshot now() {
        return step == null ? null : new Snapshot(step, trip, passedRoad,
                doneShare(step.meters, stepStartMeters), doneShare(trip.metersLeft, tripStartMeters));
    }

    private static double doneShare(int left, int start) {
        return left < 0 || start <= 0 ? 0 : 1 - Math.min(left, start) / (double) start;
    }
}
