package com.mapstowatch;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The rest of the trip, read from a line like "13 min · 4.6 km · 11:55 PM ETA". Missing parts stay empty, nothing is
 * guessed. No Android imports, so it can be unit tested.
 */
final class TripInfo {
    static final int UNKNOWN_DISTANCE = -1;
    private static final Pattern SPACES = Pattern.compile("[\\s\\u00A0\\u202F]+");
    private static final Pattern CLOCK = Pattern.compile("\\b(\\d{1,2}:\\d{2})(?:\\s?([ap])\\.?m\\b\\.?)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern DURATION = Pattern.compile("\\d+\\s*(?:hr|h|min)\\b(?:\\s*\\d+\\s*min\\b)?", Pattern.CASE_INSENSITIVE);

    final String arrival;
    final String duration;
    final String distanceLeft;
    final int metersLeft;

    private TripInfo(String arrival, String duration, String distanceLeft, int metersLeft) {
        this.arrival = arrival;
        this.duration = duration;
        this.distanceLeft = distanceLeft;
        this.metersLeft = metersLeft;
    }

    /** Uses the first line that holds an arrival time or a duration, because Maps versions put it in different places. */
    static TripInfo parse(CharSequence... lines) {
        for (CharSequence raw : lines) {
            String line = raw == null ? "" : SPACES.matcher(raw).replaceAll(" ").trim();
            Matcher clock = CLOCK.matcher(line);
            Matcher duration = DURATION.matcher(line);
            boolean hasClock = clock.find();
            boolean hasDuration = duration.find();
            if (!hasClock && !hasDuration) continue;
            Matcher distance = NavInstruction.DISTANCE.matcher(line);
            boolean hasDistance = distance.find();
            return new TripInfo(hasClock ? clock.group(1) : "", hasDuration ? duration.group() : "",
                    hasDistance ? distance.group() : "",
                    hasDistance ? NavInstruction.toMeters(distance.group(1), distance.group(2)) : UNKNOWN_DISTANCE);
        }
        return new TripInfo("", "", "", UNKNOWN_DISTANCE);
    }

    String watchTitle() {
        return arrival.isEmpty() ? "⚑ " + distanceLeft + " left" : "⚑ Arrive " + arrival;
    }

    String watchBody() {
        String separator = distanceLeft.isEmpty() || duration.isEmpty() ? "" : ", ";
        String rest = distanceLeft + separator + duration;
        return rest.isEmpty() ? "On the way" : rest + " left";
    }
}
