package com.mapstowatch;

/** Sends the arrival card three times: when the trip starts, near 5 km left and near 1 km left. */
final class ArrivalPolicy {
    private static final int FAR_METERS = 5000;
    private static final int NEAR_METERS = 1000;
    private static final int NOT_SENT = -1;

    private int lastStage = NOT_SENT;

    boolean shouldSend(TripInfo trip) {
        if (trip.metersLeft < 0) return false;
        int stage = trip.metersLeft <= NEAR_METERS ? 2 : trip.metersLeft <= FAR_METERS ? 1 : 0;
        if (stage <= lastStage) return false;
        lastStage = stage;
        return true;
    }

    void reset() {
        lastStage = NOT_SENT;
    }
}
