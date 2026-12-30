package com.mapstowatch;

import java.util.Locale;

/** The sentence spoken for one step, such as "In 200 metres, turn right onto MG Road". Can be unit tested. */
final class SpokenStep {
    private static final int METERS_PER_KM = 1000;
    private static final int COARSE_FROM_METERS = 100;
    private static final int COARSE_STEP_METERS = 50;
    private static final int FINE_STEP_METERS = 10;

    private SpokenStep() {}

    static String of(NavInstruction step) {
        String action = step.namesTheTurn() ? step.instruction : actionFor(step.direction(), step.instruction);
        String distance = distance(step.meters);
        return distance.isEmpty() ? action : "In " + distance + ", " + action;
    }

    /** Empty when the distance is unknown, or so short that the turn is now. */
    private static String distance(int meters) {
        int step = meters >= COARSE_FROM_METERS ? COARSE_STEP_METERS : FINE_STEP_METERS;
        int rounded = Math.round(meters / (float) step) * step;
        if (rounded <= 0) return "";
        if (rounded < METERS_PER_KM) return rounded + " metres";
        String km = String.format(Locale.ROOT, "%.1f", meters / (double) METERS_PER_KM).replace(".0", "");
        return km + (km.equals("1") ? " kilometre" : " kilometres");
    }

    private static String actionFor(Direction direction, String road) {
        switch (direction) {
            case LEFT: return join("turn left", "onto", road);
            case RIGHT: return join("turn right", "onto", road);
            case SLIGHT_LEFT: return join("keep left", "onto", road);
            case SLIGHT_RIGHT: return join("keep right", "onto", road);
            case U_TURN: return join("make a U-turn", "onto", road);
            case ROUNDABOUT: return join("enter the roundabout", "towards", road);
            case STRAIGHT: return join("continue straight", "on", road);
            case ARRIVE: return join("you will arrive", "at", road);
            case UNKNOWN: return join("check the map", "for", road);
            default: throw new IllegalStateException("Unhandled direction: " + direction);
        }
    }

    private static String join(String action, String link, String road) {
        if (road.isEmpty()) return action;
        boolean hasOwnLink = road.toLowerCase(Locale.ROOT).startsWith("toward");
        return action + " " + (hasOwnLink ? "" : link + " ") + road;
    }
}
