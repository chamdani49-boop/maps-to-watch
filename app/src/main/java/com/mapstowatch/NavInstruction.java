package com.mapstowatch;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One navigation step, read from the text of a Google Maps notification. No Android imports, so it can be unit tested. */
final class NavInstruction {
    static final int UNKNOWN_DISTANCE = -1;

    private static final Pattern DISTANCE =
            Pattern.compile("(\\d+(?:[.,]\\d+)*)\\s*(km|mi|ft|yd|m)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRIP_INFO =
            Pattern.compile("\\bETA\\b|\\d\\s*(?:min|hr)\\b|\\b\\d{1,2}:\\d{2}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}(?:,\\d{3})+");

    final String distanceText;
    final int meters;
    final String instruction;

    private NavInstruction(String distanceText, int meters, String instruction) {
        this.distanceText = distanceText;
        this.meters = meters;
        this.instruction = instruction;
    }

    /** Returns null when the notification holds no usable instruction. */
    static NavInstruction parse(CharSequence rawTitle, CharSequence rawText) {
        String title = instructionLine(rawTitle);
        String text = instructionLine(rawText);
        String distanceText = "";
        int meters = UNKNOWN_DISTANCE;

        Matcher inTitle = DISTANCE.matcher(title);
        Matcher inText = DISTANCE.matcher(text);
        if (inTitle.find()) {
            distanceText = inTitle.group();
            meters = toMeters(inTitle.group(1), inTitle.group(2));
            title = without(title, inTitle);
        } else if (inText.find()) {
            distanceText = inText.group();
            meters = toMeters(inText.group(1), inText.group(2));
            text = without(text, inText);
        }

        String separator = title.isEmpty() || text.isEmpty() ? "" : " - ";
        String instruction = title + separator + text;
        if (instruction.isEmpty() && distanceText.isEmpty()) return null;
        return new NavInstruction(distanceText, meters, instruction);
    }

    String watchTitle() {
        String heading = (direction().arrow + " " + distanceText).trim();
        return heading.isEmpty() ? "Navigation" : heading;
    }

    String watchBody() {
        return instruction.isEmpty() ? "Continue" : instruction;
    }

    /** UNKNOWN when the words don't name a direction (Maps may show it only as a picture). */
    Direction direction() {
        String words = instruction.toLowerCase(Locale.ROOT);
        if (words.contains("u-turn")) return Direction.U_TURN;
        if (words.contains("roundabout")) return Direction.ROUNDABOUT;
        if (words.matches(".*\\b(slight|keep) left\\b.*")) return Direction.SLIGHT_LEFT;
        if (words.matches(".*\\b(slight|keep) right\\b.*")) return Direction.SLIGHT_RIGHT;
        if (words.matches(".*\\bturn (sharp )?left\\b.*")) return Direction.LEFT;
        if (words.matches(".*\\bturn (sharp )?right\\b.*")) return Direction.RIGHT;
        if (words.matches(".*\\b(arrive|arrived|destination)\\b.*")) return Direction.ARRIVE;
        if (words.matches(".*\\b(continue|straight|head)\\b.*")) return Direction.STRAIGHT;
        return Direction.UNKNOWN;
    }

    private static String instructionLine(CharSequence raw) {
        String line = raw == null ? "" : raw.toString().replaceAll("[\\s\\u00A0\\u202F]+", " ").trim();
        return TRIP_INFO.matcher(line).find() ? "" : line;
    }

    private static String without(String line, Matcher match) {
        String rest = line.substring(0, match.start()) + line.substring(match.end());
        return rest.replaceAll("^[\\s\\-–—·•,:]+|[\\s\\-–—·•,:]+$", "");
    }

    private static int toMeters(String number, String unit) {
        String plain = THOUSANDS.matcher(number).matches() ? number.replace(",", "") : number.replace(',', '.');
        double amount;
        try {
            amount = Double.parseDouble(plain);
        } catch (NumberFormatException e) {
            return UNKNOWN_DISTANCE;
        }
        switch (unit.toLowerCase(Locale.ROOT)) {
            case "km": return (int) Math.round(amount * 1000);
            case "mi": return (int) Math.round(amount * 1609.344);
            case "ft": return (int) Math.round(amount * 0.3048);
            case "yd": return (int) Math.round(amount * 0.9144);
            default: return (int) Math.round(amount);
        }
    }
}
