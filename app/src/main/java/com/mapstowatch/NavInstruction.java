package com.mapstowatch;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One navigation step, read from the text of a Google Maps notification. No Android imports, so it can be unit tested. */
final class NavInstruction {
    static final int UNKNOWN_DISTANCE = -1;

    static final Pattern DISTANCE =
            Pattern.compile("(\\d+(?:[.,]\\d+)*)\\s*(km|mi|ft|yd|m)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRIP_INFO =
            Pattern.compile("\\bETA\\b|\\d\\s*(?:min|hr)\\b|\\b\\d{1,2}:\\d{2}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROAD = Pattern.compile("\\b(?:onto|towards?)\\s+(.+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}(?:,\\d{3})+");

    /** UNKNOWN has no phrase: Maps often sends only the road name, and shows the turn as a picture. */
    private static final Map<Direction, Pattern> PHRASES = new EnumMap<>(Direction.class);

    static {
        PHRASES.put(Direction.U_TURN, Pattern.compile("\\bu-turn\\b"));
        PHRASES.put(Direction.ROUNDABOUT, Pattern.compile("\\broundabout\\b"));
        PHRASES.put(Direction.SLIGHT_LEFT, Pattern.compile("\\b(slight|keep|turn slightly) left\\b"));
        PHRASES.put(Direction.SLIGHT_RIGHT, Pattern.compile("\\b(slight|keep|turn slightly) right\\b"));
        PHRASES.put(Direction.LEFT, Pattern.compile("\\b(turn|sharp) (sharp )?left\\b"));
        PHRASES.put(Direction.RIGHT, Pattern.compile("\\b(turn|sharp) (sharp )?right\\b"));
        PHRASES.put(Direction.ARRIVE, Pattern.compile("\\b(arrive|arrived|destination)\\b"));
        PHRASES.put(Direction.STRAIGHT, Pattern.compile("\\b(continue|straight|head)\\b"));
    }

    final String distanceText;
    final int meters;
    final String instruction;
    private final Direction pictured;

    private NavInstruction(String distanceText, int meters, String instruction, Direction pictured) {
        this.distanceText = distanceText;
        this.meters = meters;
        this.instruction = instruction;
        this.pictured = pictured;
    }

    /** pictured is the turn in the notification's picture. Returns null when there is no usable instruction. */
    static NavInstruction parse(CharSequence rawTitle, CharSequence rawText, Direction pictured) {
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
        return new NavInstruction(distanceText, meters, instruction, pictured);
    }

    String watchTitle() {
        String heading = (direction().arrow + " " + distanceText).trim();
        return heading.isEmpty() ? "Navigation" : heading;
    }

    String watchBody() {
        return instruction.isEmpty() ? "Continue" : instruction;
    }

    /** Only the road, for screens that already show the turn: "Lake Road" from "Turn right onto Lake Road". */
    String road() {
        Matcher named = ROAD.matcher(instruction);
        return named.find() ? named.group(1) : watchBody();
    }

    /** The picture is Google's own turn, so it wins. A road name can hold misleading words, like "Head Post Office Rd". */
    Direction direction() {
        return pictured == Direction.UNKNOWN ? directionInWords() : pictured;
    }

    /** False when the text is only a road name, and the turn came from the picture. */
    boolean namesTheTurn() {
        return pictured == Direction.UNKNOWN ? direction() != Direction.UNKNOWN : directionInWords() == pictured;
    }

    /** The first turn named in the text, because Maps can add the one after it ("Turn right, then turn left"). */
    private Direction directionInWords() {
        String words = instruction.toLowerCase(Locale.ROOT);
        Direction first = Direction.UNKNOWN;
        int firstAt = Integer.MAX_VALUE;
        for (Map.Entry<Direction, Pattern> phrase : PHRASES.entrySet()) {
            Matcher match = phrase.getValue().matcher(words);
            if (match.find() && match.start() < firstAt) {
                first = phrase.getKey();
                firstAt = match.start();
            }
        }
        return first;
    }

    private static String instructionLine(CharSequence raw) {
        String line = raw == null ? "" : raw.toString().replaceAll("[\\s\\u00A0\\u202F]+", " ").trim();
        return TRIP_INFO.matcher(line).find() ? "" : line;
    }

    private static String without(String line, Matcher match) {
        String rest = line.substring(0, match.start()) + line.substring(match.end());
        return rest.replaceAll("^[\\s\\-–—·•,:]+|[\\s\\-–—·•,:]+$", "");
    }

    static int toMeters(String number, String unit) {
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
