package com.mapstowatch;

/** Maps updates every few metres. This picks the few updates worth buzzing the wrist for. */
final class AlertPolicy {
    /** Edit these to get more or fewer alerts per turn. */
    private static final int[] ALERT_AT_METERS = {1000, 500, 200, 50};
    /** GPS jitter is smaller than this; a bigger jump means a new step with the same wording. */
    private static final int NEW_STEP_JUMP_METERS = 150;

    private String lastInstruction;
    private int lastMeters;
    private int lastStage;

    boolean shouldSend(NavInstruction step) {
        boolean isNewStep = !step.instruction.equals(lastInstruction)
                || (lastMeters >= 0 && step.meters - lastMeters > NEW_STEP_JUMP_METERS);
        int stage = stageOf(step.meters);
        boolean isCloser = stage > lastStage;
        lastInstruction = step.instruction;
        if (step.meters >= 0) lastMeters = step.meters;
        if (isNewStep) {
            lastMeters = step.meters;
            lastStage = stage;
        } else if (isCloser) {
            lastStage = stage;
        }
        return isNewStep || isCloser;
    }

    void reset() {
        lastInstruction = null;
    }

    private static int stageOf(int meters) {
        if (meters < 0) return 0;
        int stage = 0;
        for (int limit : ALERT_AT_METERS) if (meters <= limit) stage++;
        return stage;
    }
}
