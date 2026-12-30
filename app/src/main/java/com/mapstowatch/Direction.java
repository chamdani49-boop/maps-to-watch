package com.mapstowatch;

/**
 * A turn, with the text arrow for the Music screen and the weather codes that show its pictures on the watch face:
 * close (the lane bends), ahead (the lane is still straight, distance in metres) and far (straight, distance in km).
 */
enum Direction {
    // Gadgetbridge turns each code into the Xiaomi number in the comment. Keep them in step with
    // SLOTS in watchface/make_night_face.py.
    STRAIGHT("↑", 504, 504, 801), // 12, 12, 1
    LEFT("←", 503, 500, 804), // 11, 7, 2
    RIGHT("→", 502, 501, 521), // 10, 8, 3
    SLIGHT_LEFT("↖", 602, 600, 211), // 16, 14, 4
    SLIGHT_RIGHT("↗", 622, 601, 906), // 17, 15, 5
    U_TURN("↶", 611, 611, 522), // 6, 6, 9
    ROUNDABOUT("↻", 615, 615, 701), // 13, 13, 18
    ARRIVE("⚑", 511, 511, 801), // 19, 19, 1
    UNKNOWN("", 751, 751, 761); // 20, 20, 29

    final String arrow;
    final int closeCode;
    final int aheadCode;
    final int farCode;

    Direction(String arrow, int closeCode, int aheadCode, int farCode) {
        this.arrow = arrow;
        this.closeCode = closeCode;
        this.aheadCode = aheadCode;
        this.farCode = farCode;
    }
}
