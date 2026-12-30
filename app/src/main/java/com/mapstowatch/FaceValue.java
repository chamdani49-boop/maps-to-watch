package com.mapstowatch;

/** The number and weather code that show one step on the watch face. No Android imports, so it can be unit tested. */
final class FaceValue {
    /** The lane bends only when the turn is this close, so a distant turn isn't mistaken for the next bend. */
    static final int CLOSE_METERS = 300;
    /** Straight on with no number, for steps like "Head north". Xiaomi number 30. */
    static final int NO_DISTANCE_CODE = 781;
    /** The watch drops the first digit of a four-digit number, so from here the face shows kilometres. */
    private static final int KM_FROM_METERS = 1000;
    private static final int METERS_PER_TENTH_KM = 100;
    /** The face draws the decimal point between two digits, so 9.9 km is the most it can show. */
    private static final int MAX_TENTHS_KM = 99;

    final int number;
    final int code;

    private FaceValue(int number, int code) {
        this.number = number;
        this.code = code;
    }

    static FaceValue of(Direction direction, int meters) {
        if (meters < 0) return new FaceValue(0, direction == Direction.STRAIGHT ? NO_DISTANCE_CODE : direction.closeCode);
        if (meters >= KM_FROM_METERS) {
            int tenths = Math.round(meters / (float) METERS_PER_TENTH_KM);
            return new FaceValue(Math.min(tenths, MAX_TENTHS_KM), direction.farCode);
        }
        return new FaceValue(meters, meters > CLOSE_METERS ? direction.aheadCode : direction.closeCode);
    }
}
